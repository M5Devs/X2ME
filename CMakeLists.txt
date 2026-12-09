cmake_minimum_required(VERSION 3.16)

project(X2ME VERSION 0.1.0 LANGUAGES C CXX)

set(CMAKE_C_STANDARD 99)
set(CMAKE_C_STANDARD_REQUIRED ON)
set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)
set(CMAKE_EXPORT_COMPILE_COMMANDS ON)

option(X2ME_BUILD_JARS "Build the Java runtime + X2ME class archives with the local JDK" ON)

# ---------------------------------------------------------------------------
# SDL2
# ---------------------------------------------------------------------------
find_package(SDL2 QUIET)
if(TARGET SDL2::SDL2)
	set(X2ME_SDL2_TARGET SDL2::SDL2)
elseif(TARGET SDL2::SDL2-static)
	set(X2ME_SDL2_TARGET SDL2::SDL2-static)
else()
	find_package(PkgConfig REQUIRED)
	pkg_check_modules(SDL2 REQUIRED IMPORTED_TARGET sdl2)
	set(X2ME_SDL2_TARGET PkgConfig::SDL2)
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

target_compile_definitions(x2me PRIVATE
	X2ME_VERSION="${PROJECT_VERSION}-phase4"
	X2ME_DEFAULT_BOOT_JAR="${X2ME_BOOT_JAR}"
	X2ME_DEFAULT_APP_JAR="${X2ME_APP_JAR}")

target_link_libraries(x2me PRIVATE x2me_minijvm ${X2ME_SDL2_TARGET})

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
