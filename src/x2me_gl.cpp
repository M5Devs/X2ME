/*
 * X2ME - portable OpenGL ES 2.0 / WebGL scene backend.
 * Copyright (C) 2026 The X2ME Contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 *
 * This file deliberately uses only GLES2 entry points and GLSL ES 1.00
 * shaders. Emscripten maps the same calls to WebGL1, so the shader path is
 * shared between native desktop and the browser build.
 */

#include "x2me_gl.h"

#include <cstdio>
#include <cstring>

#if defined(X2ME_HAS_GLES2)
#include <SDL.h>
#include <SDL_opengles2.h>

namespace {

const char* kVertexShader =
        "attribute vec2 a_position;\n"
        "attribute vec3 a_color;\n"
        "varying vec3 v_color;\n"
        "void main() {\n"
        "    v_color = a_color;\n"
        "    gl_Position = vec4(a_position, 0.0, 1.0);\n"
        "}\n";

const char* kFragmentShader =
        "precision mediump float;\n"
        "varying vec3 v_color;\n"
        "void main() {\n"
        "    gl_FragColor = vec4(v_color, 1.0);\n"
        "}\n";

SDL_Window* g_window = nullptr;
SDL_GLContext g_context = nullptr;

bool ensure_context()
{
        if (g_context != nullptr) {
                return true;
        }
        if (SDL_WasInit(SDL_INIT_VIDEO) == 0 && SDL_InitSubSystem(SDL_INIT_VIDEO) != 0) {
                return false;
        }
        SDL_GL_SetAttribute(SDL_GL_CONTEXT_PROFILE_MASK, SDL_GL_CONTEXT_PROFILE_ES);
        SDL_GL_SetAttribute(SDL_GL_CONTEXT_MAJOR_VERSION, 2);
        SDL_GL_SetAttribute(SDL_GL_CONTEXT_MINOR_VERSION, 0);
        g_window = SDL_CreateWindow("x2me-gles2", 0, 0, 64, 64,
                                    SDL_WINDOW_OPENGL | SDL_WINDOW_HIDDEN);
        if (g_window == nullptr) {
                SDL_GL_SetAttribute(SDL_GL_CONTEXT_PROFILE_MASK, 0);
                g_window = SDL_CreateWindow("x2me-gles2", 0, 0, 64, 64,
                                            SDL_WINDOW_OPENGL | SDL_WINDOW_HIDDEN);
        }
        if (g_window == nullptr) {
                return false;
        }
        g_context = SDL_GL_CreateContext(g_window);
        if (g_context == nullptr) {
                SDL_DestroyWindow(g_window);
                g_window = nullptr;
                return false;
        }
        return SDL_GL_MakeCurrent(g_window, g_context) == 0;
}

GLuint compile_shader(GLenum type, const char* source)
{
        GLuint shader = glCreateShader(type);
        glShaderSource(shader, 1, &source, nullptr);
        glCompileShader(shader);
        GLint ok = 0;
        glGetShaderiv(shader, GL_COMPILE_STATUS, &ok);
        if (ok == 0) {
                char log[512];
                glGetShaderInfoLog(shader, sizeof(log), nullptr, log);
                std::fprintf(stderr, "[X2ME] GLES2 shader compile failed: %s\n", log);
                glDeleteShader(shader);
                return 0;
        }
        return shader;
}

GLuint build_program()
{
        GLuint vertex = compile_shader(GL_VERTEX_SHADER, kVertexShader);
        GLuint fragment = compile_shader(GL_FRAGMENT_SHADER, kFragmentShader);
        if (vertex == 0 || fragment == 0) {
                return 0;
        }
        GLuint program = glCreateProgram();
        glAttachShader(program, vertex);
        glAttachShader(program, fragment);
        glLinkProgram(program);
        glDeleteShader(vertex);
        glDeleteShader(fragment);
        GLint ok = 0;
        glGetProgramiv(program, GL_LINK_STATUS, &ok);
        if (ok == 0) {
                char log[512];
                glGetProgramInfoLog(program, sizeof(log), nullptr, log);
                std::fprintf(stderr, "[X2ME] GLES2 program link failed: %s\n", log);
                glDeleteProgram(program);
                return 0;
        }
        return program;
}

} // namespace

#endif // X2ME_HAS_GLES2

namespace x2me {

bool gles_available()
{
#if defined(X2ME_HAS_GLES2)
        return true;
#else
        return false;
#endif
}

int gles_smoke_test(int32_t* pixels, int width, int height)
{
#if defined(X2ME_HAS_GLES2)
        if (pixels == nullptr || width <= 0 || height <= 0 || !ensure_context()) {
                return 0;
        }
        GLuint program = build_program();
        if (program == 0) {
                return 0;
        }

        GLuint texture = 0;
        glGenTextures(1, &texture);
        glBindTexture(GL_TEXTURE_2D, texture);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_NEAREST);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_NEAREST);
        glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA, width, height, 0, GL_RGBA,
                     GL_UNSIGNED_BYTE, nullptr);

        GLuint framebuffer = 0;
        glGenFramebuffers(1, &framebuffer);
        glBindFramebuffer(GL_FRAMEBUFFER, framebuffer);
        glFramebufferTexture2D(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_TEXTURE_2D, texture, 0);
        if (glCheckFramebufferStatus(GL_FRAMEBUFFER) != GL_FRAMEBUFFER_COMPLETE) {
                std::fprintf(stderr, "[X2ME] GLES2 framebuffer incomplete\n");
                glDeleteFramebuffers(1, &framebuffer);
                glDeleteTextures(1, &texture);
                glDeleteProgram(program);
                return 0;
        }

        static const GLfloat vertices[] = {
                -0.8f, -0.8f, 1.0f, 0.2f, 0.2f,
                 0.8f, -0.8f, 0.2f, 1.0f, 0.2f,
                 0.0f,  0.8f, 0.2f, 0.2f, 1.0f,
        };
        glViewport(0, 0, width, height);
        glClearColor(0.0f, 0.0f, 0.0f, 1.0f);
        glClear(GL_COLOR_BUFFER_BIT);
        glUseProgram(program);
        GLint position = glGetAttribLocation(program, "a_position");
        GLint color = glGetAttribLocation(program, "a_color");
        glEnableVertexAttribArray((GLuint) position);
        glEnableVertexAttribArray((GLuint) color);
        glVertexAttribPointer((GLuint) position, 2, GL_FLOAT, GL_FALSE,
                              5 * sizeof(GLfloat), vertices);
        glVertexAttribPointer((GLuint) color, 3, GL_FLOAT, GL_FALSE,
                              5 * sizeof(GLfloat), vertices + 2);
        glDrawArrays(GL_TRIANGLES, 0, 3);

        unsigned char* rgba = new unsigned char[(size_t) width * height * 4];
        glReadPixels(0, 0, width, height, GL_RGBA, GL_UNSIGNED_BYTE, rgba);
        for (int y = 0; y < height; y++) {
                const unsigned char* src = rgba + (size_t) (height - 1 - y) * width * 4;
                for (int x = 0; x < width; x++) {
                        pixels[y * width + x] = 0xFF000000
                                | (src[x * 4 + 0] << 16)
                                | (src[x * 4 + 1] << 8)
                                | src[x * 4 + 2];
                }
        }
        delete[] rgba;

        glBindFramebuffer(GL_FRAMEBUFFER, 0);
        glDeleteFramebuffers(1, &framebuffer);
        glDeleteTextures(1, &texture);
        glDeleteProgram(program);
        return glGetError() == GL_NO_ERROR ? 1 : 0;
#else
        (void) pixels;
        (void) width;
        (void) height;
        return 0;
#endif
}

} // namespace x2me
