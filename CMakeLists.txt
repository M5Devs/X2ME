cmake_minimum_required(VERSION 3.16)

project(X2ME VERSION 0.1.0 LANGUAGES C CXX)

set(CMAKE_C_STANDARD 99)
set(CMAKE_C_STANDARD_REQUIRED ON)
set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)
set(CMAKE_EXPORT_COMPILE_COMMANDS ON)

option(X2ME_BUILD_JARS "Build the Java runtime + X2ME class archives with the local JDK" ON)
option(X2ME_FETCH_SDL2 "Fetch SDL2 with FetchContent when it is not installed" ON)

# ---------------------------------------------------------------------------
# SDL2
# ---------------------------------------------------------------------------
if(EMSCRIPTEN)
        # Emscripten provides SDL2 as a port; -sUSE_SDL=2 is added at link time.
        set(X2ME_SDL2_TARGET "")
else()
        find_package(SDL2 QUIET)
        if(TARGET SDL2::SDL2-static)
                set(X2ME_SDL2_TARGET SDL2::SDL2-static)
        elseif(TARGET SDL2::SDL2)
                set(X2ME_SDL2_TARGET SDL2::SDL2)
        else()
                find_package(PkgConfig QUIET)
                if(PkgConfig_FOUND)
                        pkg_check_modules(SDL2 QUIET IMPORTED_TARGET sdl2)
                endif()
                if(TARGET PkgConfig::SDL2)
                        set(X2ME_SDL2_TARGET PkgConfig::SDL2)
                elseif(X2ME_FETCH_SDL2)
                        include(FetchContent)
                        set(SDL2_BUILD_TESTS OFF CACHE BOOL "" FORCE)
                        set(SDL2_BUILD_EXAMPLES OFF CACHE BOOL "" FORCE)
                        set(SDL_SHARED OFF CACHE BOOL "" FORCE)
                        set(SDL_STATIC ON CACHE BOOL "" FORCE)
                        FetchContent_Declare(SDL2
                                GIT_REPOSITORY https://github.com/libsdl-org/SDL.git
                                GIT_TAG release-2.30.9
                                GIT_SHALLOW TRUE)
                        FetchContent_MakeAvailable(SDL2)
                        if(TARGET SDL2::SDL2-static)
                                set(X2ME_SDL2_TARGET SDL2::SDL2-static)
                        elseif(TARGET SDL2::SDL2)
                                set(X2ME_SDL2_TARGET SDL2::SDL2)
                        else()
                                message(FATAL_ERROR "SDL2 FetchContent did not define SDL2::SDL2")
                        endif()
                else()
                        message(FATAL_ERROR "SDL2 not found. Install SDL2 development files or enable -DX2ME_FETCH_SDL2=ON.")
                endif()
        endif()
endif()

# ---------------------------------------------------------------------------
# miniJVM (static library)
# ---------------------------------------------------------------------------
include(cmake/MiniJVM.cmake)

# ---------------------------------------------------------------------------
# Java archives (bootstrap class library + X2ME classes)
# ---------------------------------------------------------------------------
set(X2ME_JAR_DIR "${CMAKE_BINARY_DIR}/jars")
set(X2ME_BOOT_JAR "${X2ME_JAR_DIR}/minijvm_rt.jar")
set(X2ME_APP_JAR "${X2ME_JAR_DIR}/x2me.jar")

find_program(JAVAC_EXECUTABLE javac)
find_program(JAR_EXECUTABLE jar)

if(X2ME_BUILD_JARS)
        if(NOT JAVAC_EXECUTABLE OR NOT JAR_EXECUTABLE)
                message(FATAL_ERROR "javac/jar not found. Install a JDK or configure with -DX2ME_BUILD_JARS=OFF.")
        endif()
        add_custom_target(jars
                COMMAND "${CMAKE_SOURCE_DIR}/tools/build_jars.sh" "${X2ME_JAR_DIR}"
                WORKING_DIRECTORY "${CMAKE_SOURCE_DIR}"
                COMMENT "Building minijvm_rt.jar and x2me.jar"
                VERBATIM)
endif()

# ---------------------------------------------------------------------------
# Emulator executable
# ---------------------------------------------------------------------------
add_executable(x2me
        src/main.cpp
        src/x2me_host.cpp
        src/x2me_port.cpp
        src/x2me_audio.cpp
        src/x2me_gl.cpp
        src/stb_image_impl.cpp)

target_include_directories(x2me PRIVATE src third_party/stb)

if(EMSCRIPTEN)
        set(X2ME_DEFAULT_BOOT_JAR "/assets/minijvm_rt.jar")
        set(X2ME_DEFAULT_APP_JAR "/assets/x2me.jar")
else()
        set(X2ME_DEFAULT_BOOT_JAR "${X2ME_BOOT_JAR}")
        set(X2ME_DEFAULT_APP_JAR "${X2ME_APP_JAR}")
endif()

target_compile_definitions(x2me PRIVATE
        SDL_MAIN_HANDLED
        X2ME_VERSION="${PROJECT_VERSION}-phase5"
        X2ME_DEFAULT_BOOT_JAR="${X2ME_DEFAULT_BOOT_JAR}"
        X2ME_DEFAULT_APP_JAR="${X2ME_DEFAULT_APP_JAR}")

if(X2ME_SDL2_TARGET)
        target_link_libraries(x2me PRIVATE x2me_minijvm ${X2ME_SDL2_TARGET})
else()
        target_link_libraries(x2me PRIVATE x2me_minijvm)
endif()

# Optional GLES2 path. Emscripten maps these calls to WebGL1; desktop builds
# use libGLESv2 when available, and otherwise fall back to the software
# rasterizer through the stub in x2me_gl.cpp.
if(EMSCRIPTEN)
        target_compile_definitions(x2me PRIVATE X2ME_HAS_GLES2=1)
else()
        find_package(PkgConfig QUIET)
        if(PkgConfig_FOUND)
                pkg_check_modules(GLESV2 QUIET glesv2)
        endif()
        if(GLESV2_FOUND)
                target_compile_definitions(x2me PRIVATE X2ME_HAS_GLES2=1)
                target_include_directories(x2me PRIVATE ${GLESV2_INCLUDE_DIRS})
                target_link_libraries(x2me PRIVATE ${GLESV2_LIBRARIES})
        endif()
endif()

if(EMSCRIPTEN)
        # J2ME games commonly spawn a java.lang.Thread for their game loop
        # (e.g. 2048's Scene.run). miniJVM maps Thread.start() to
        # pthread_create, so the Web build must provide real workers.
        target_compile_options(x2me PRIVATE -sUSE_SDL=2 -pthread)
        target_link_options(x2me PRIVATE
                -sUSE_SDL=2
                -pthread
                -sFULL_ES2=1
                -sALLOW_MEMORY_GROWTH=1
                -sFORCE_FILESYSTEM=1
                -sEXIT_RUNTIME=0
                -sSTACK_SIZE=2097152
                -sDEFAULT_PTHREAD_STACK_SIZE=2097152
                -sPTHREAD_POOL_SIZE=8
                -sPTHREAD_POOL_SIZE_STRICT=0
                -sEXPORTED_RUNTIME_METHODS=['ccall','FS','IDBFS']
                -sEXPORTED_FUNCTIONS=['_main','_x2me_boot_jar','_x2me_key_event','_x2me_pointer_event','_x2me_web_key','_x2me_frame_count','_x2me_framebuffer_ptr','_x2me_framebuffer_bytes','_x2me_set_screen_size','_x2me_detect_screen']
                -lidbfs.js
                "--preload-file=${X2ME_BOOT_JAR}@/assets/minijvm_rt.jar"
                "--preload-file=${X2ME_APP_JAR}@/assets/x2me.jar")
        set_target_properties(x2me PROPERTIES SUFFIX ".js")
endif()

if(X2ME_BUILD_JARS)
        add_dependencies(x2me jars)
        add_custom_target(run_poc
                COMMAND x2me --frames 120 --screenshot "${CMAKE_BINARY_DIR}/poc.bmp"
                DEPENDS x2me
                WORKING_DIRECTORY "${CMAKE_BINARY_DIR}"
                COMMENT "Run the phase 1 SDL2 + miniJVM proof of concept")
endif()

install(TARGETS x2me RUNTIME DESTINATION bin)
install(FILES "${X2ME_BOOT_JAR}" "${X2ME_APP_JAR}" DESTINATION share/x2me OPTIONAL)
install(FILES README.md LICENSE NOTICE DESTINATION share/doc/x2me OPTIONAL)
