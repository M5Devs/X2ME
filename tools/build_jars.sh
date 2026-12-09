#!/usr/bin/env bash
#
# X2ME - cross-platform J2ME emulator
# Copyright (C) 2026 The X2ME Contributors
# SPDX-License-Identifier: GPL-3.0-or-later
#
# Builds the two Java archives used by the phase 1 PoC:
#   minijvm_rt.jar  miniJVM bootstrap class library (from deps/miniJVM)
#   x2me.jar        javax.microedition subset + x2me launcher + PoC MIDlet
#
# The miniJVM class library redefines java.*/sun.* classes, so it must be
# compiled with a JDK 8 javac or the Eclipse batch compiler (ecj). Newer javac
# releases reject java.* packages through the module system.
#
# Usage: tools/build_jars.sh [output-dir]

set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
OUT="${1:-${ROOT}/build/jars}"
MJ="${ROOT}/deps/miniJVM"

JAVAC="${JAVAC:-javac}"
JAR="${JAR:-jar}"

WORK="${OUT}/.work"
mkdir -p "${OUT}" "${WORK}"

log() { printf '[jars] %s\n' "$*"; }

native_path() {
        if command -v cygpath >/dev/null 2>&1; then
                cygpath -w "$1"
        else
                printf '%s\n' "$1"
        fi
}

jdk_major() {
	"${JAVAC}" -version 2>&1 | sed -E 's/.* ([0-9]+)(\..*)?/\1/'
}

# Locate an Eclipse batch compiler; returns a command prefix array via ECJ_CMD.
find_ecj() {
	if [ -n "${ECJ_JAR:-}" ] && [ -f "${ECJ_JAR}" ]; then
		ECJ_CMD=(java -jar "${ECJ_JAR}")
		return 0
	fi
	if command -v ecj >/dev/null 2>&1; then
		if ecj -version >/dev/null 2>&1; then
			ECJ_CMD=(ecj)
			return 0
		fi
	fi
	for jar in /usr/share/java/eclipse-jdt-core.jar \
	           /usr/share/java/eclipse-jdt-core-compiler-batch.jar; do
		if [ -f "${jar}" ]; then
			local cp="/usr/share/java/eclipse-jdt-core.jar"
			[ -f /usr/share/java/eclipse-jdt-core-compiler-batch.jar ] && \
				cp="${cp}:/usr/share/java/eclipse-jdt-core-compiler-batch.jar"
			ECJ_CMD=(java -cp "${cp}" org.eclipse.jdt.internal.compiler.batch.Main)
			return 0
		fi
	done
	return 1
}

build_rt_jar() {
	local src="${MJ}/minijvm/java/src/main"
	local classes="${WORK}/rt-classes"
	local jar_out="${OUT}/minijvm_rt.jar"

	if [ ! -d "${src}" ]; then
		log "ERROR: ${src} not found. Clone miniJVM into deps/miniJVM."
		exit 1
	fi

	log "compiling miniJVM bootstrap classes"
	rm -rf "${classes}"
	mkdir -p "${classes}"
	(cd "${src}" && find . -name '*.java' | sed 's|^\./||' | sort) > "${WORK}/rt-sources.txt"

	local major
	major="$(jdk_major)"
	if [ "${major}" -le 8 ] 2>/dev/null; then
		(cd "${src}" && "${JAVAC}" -nowarn -encoding utf-8 -d "${classes}" @"${WORK}/rt-sources.txt")
	else
		if ! find_ecj; then
			log "ERROR: JDK ${major} cannot compile java.* sources."
			log "       Install ecj (apt install ecj) or use a JDK 8 javac."
			exit 1
		fi
		log "using Eclipse batch compiler: ${ECJ_CMD[*]}"
		(cd "${src}" && "${ECJ_CMD[@]}" -source 1.8 -target 1.8 -nowarn -encoding utf-8 \
			-d "${classes}" @"${WORK}/rt-sources.txt")
	fi

	if [ -d "${src}/resource" ]; then
		cp -R "${src}/resource/." "${classes}/"
	fi
	"${JAR}" cf "${jar_out}" -C "${classes}" .
	log "wrote ${jar_out}"
}

build_x2me_jar() {
	local src="${ROOT}/java/src"
	local classes="${WORK}/x2me-classes"
	local jar_out="${OUT}/x2me.jar"

	log "compiling X2ME Java classes"
	rm -rf "${classes}"
	mkdir -p "${classes}"
	(cd "${src}" && find . -name '*.java' | sed 's|^\./||' | sort) > "${WORK}/x2me-sources.txt"
	local major
	major="$(jdk_major)"
	if [ "${major}" -le 8 ] 2>/dev/null; then
		(cd "${src}" && "${JAVAC}" -nowarn -encoding utf-8 -cp "${OUT}/minijvm_rt.jar" \
			-d "${classes}" @"${WORK}/x2me-sources.txt")
	else
		(cd "${src}" && "${JAVAC}" --release 8 -Xlint:-options -encoding utf-8 -cp "${OUT}/minijvm_rt.jar" \
			-d "${classes}" @"${WORK}/x2me-sources.txt")
	fi
	"${JAR}" cf "${jar_out}" -C "${classes}" .
	log "wrote ${jar_out}"
}

augment_rt_jar() {
        local rt_classes="${WORK}/rt-classes"
        local x2me_classes="${WORK}/x2me-classes"
        local jar_out="${OUT}/minijvm_rt.jar"

        # Connector resolves protocol classes through the bootstrap loader.
        # JSR-75's Protocol and its small suite/filesystem support must therefore
        # live in the bootstrap archive, while still reusing the X2ME sources.
        mkdir -p "${rt_classes}"
        for pkg in org/mini/net/file javax/microedition/io/file x2me/suite; do
                if [ -d "${x2me_classes}/${pkg}" ]; then
                        mkdir -p "${rt_classes}/${pkg}"
                        cp -R "${x2me_classes}/${pkg}/." "${rt_classes}/${pkg}/"
                fi
        done
        "${JAR}" cf "${jar_out}" -C "${rt_classes}" .
        log "augmented ${jar_out} with the JSR-75 bootstrap protocol"
}

build_rt_jar
build_x2me_jar
augment_rt_jar

log "done:"
ls -lh "${OUT}"/*.jar
