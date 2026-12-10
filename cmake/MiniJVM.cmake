# X2ME - cross-platform J2ME emulator
# Copyright (C) 2026 The X2ME Contributors
#
# Builds the miniJVM C sources (deps/miniJVM/minijvm/c) as a static library.
# The checkout is used as cloned by tools/fetch_deps.sh, which applies
# patches/minijvm-x2me.patch; this file itself never edits upstream sources.

set(X2ME_MINIJVM_DIR "${CMAKE_SOURCE_DIR}/deps/miniJVM"
    CACHE PATH "Path to a miniJVM checkout")

set(_mj "${X2ME_MINIJVM_DIR}/minijvm/c")

if(NOT EXISTS "${_mj}/jvm/jvm.h")
	message(FATAL_ERROR
		"miniJVM sources not found at ${_mj}.\n"
		"Run: git clone --depth 1 https://github.com/digitalgust/miniJVM.git deps/miniJVM")
endif()

file(GLOB MINIJVM_JVM_SOURCES CONFIGURE_DEPENDS "${_mj}/jvm/*.c")
file(GLOB MINIJVM_UTIL_SOURCES CONFIGURE_DEPENDS "${_mj}/utils/*.c")
file(GLOB MINIJVM_HTTPS_SOURCES CONFIGURE_DEPENDS "${_mj}/utils/https/*.c")
file(GLOB MINIJVM_TLS_SOURCES CONFIGURE_DEPENDS "${_mj}/utils/https/mbedtls/library/*.c")

if(EMSCRIPTEN)
        # SLJIT has no WebAssembly backend; wasm32 makes miniJVM itself disable JIT.
        set(MINIJVM_JIT_SOURCE "")
else()
        set(MINIJVM_JIT_SOURCE "${_mj}/utils/sljit/sljitLir.c")
endif()

add_library(x2me_minijvm STATIC
	${MINIJVM_JVM_SOURCES}
	${MINIJVM_UTIL_SOURCES}
	${MINIJVM_HTTPS_SOURCES}
	${MINIJVM_TLS_SOURCES}
	${MINIJVM_JIT_SOURCE}
	"${_mj}/utils/mimalloc/src/static.c")

target_include_directories(x2me_minijvm PUBLIC
	"${_mj}/jvm"
	"${_mj}/utils"
	"${_mj}/utils/sljit"
	"${_mj}/utils/https"
	"${_mj}/utils/https/mbedtls/include"
	"${_mj}/utils/mimalloc/include")

target_compile_definitions(x2me_minijvm PUBLIC
	_JVM_DEBUG_LOG_LEVEL=0)

set_target_properties(x2me_minijvm PROPERTIES
	POSITION_INDEPENDENT_CODE ON
	C_STANDARD 99
	C_STANDARD_REQUIRED ON)

if(MSVC)
	target_compile_options(x2me_minijvm PRIVATE /w /utf-8)
else()
	target_compile_options(x2me_minijvm PRIVATE -w)
endif()

if(EMSCRIPTEN)
	# Emscripten is POSIX-like but does not define __linux__; miniJVM's
	# platform headers otherwise fall through to the Windows branch.
	target_compile_definitions(x2me_minijvm PUBLIC __JVM_OS_LINUX__=1)
	# The VM starts a GC thread and every java.lang.Thread through pthread;
	# wasm shared memory requires atomics on every translation unit.
	target_compile_options(x2me_minijvm PRIVATE -pthread)
	target_link_libraries(x2me_minijvm PUBLIC m)
else()
	find_package(Threads REQUIRED)
	target_link_libraries(x2me_minijvm PUBLIC Threads::Threads)
	if(WIN32)
		target_link_libraries(x2me_minijvm PUBLIC ws2_32)
	elseif(APPLE)
		target_link_libraries(x2me_minijvm PUBLIC m)
	else()
		target_link_libraries(x2me_minijvm PUBLIC m dl)
	endif()
endif()
