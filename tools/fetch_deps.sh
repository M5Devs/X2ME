#!/usr/bin/env bash
#
# X2ME - cross-platform J2ME emulator
# Copyright (C) 2026 The X2ME Contributors
# SPDX-License-Identifier: GPL-3.0-or-later
#
# Clones the reference sources at the revisions audited in AUDIT.md.
# deps/ is intentionally not committed (see .gitignore).

set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
DEPS="${ROOT}/deps"
mkdir -p "${DEPS}"

MINIJVM_REV="3183380"
J2ME_LOADER_REV="776f13e"

clone_at() {
	local url="$1" dest="$2" rev="$3"
	if [ -d "${dest}/.git" ]; then
		printf '[deps] %s already present\n' "${dest}"
		return 0
	fi
	printf '[deps] cloning %s\n' "${url}"
	git clone "${url}" "${dest}"
	git -C "${dest}" checkout --quiet "${rev}"
	printf '[deps] %s @ %s\n' "${dest}" "$(git -C "${dest}" rev-parse --short HEAD)"
}

clone_at https://github.com/digitalgust/miniJVM.git \
	"${DEPS}/miniJVM" "${MINIJVM_REV}"
clone_at https://github.com/nikita36078/J2ME-Loader.git \
	"${DEPS}/J2ME-Loader" "${J2ME_LOADER_REV}"

printf '[deps] done\n'
