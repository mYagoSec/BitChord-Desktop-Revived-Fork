cmake_minimum_required(VERSION 3.20)

if(POLICY CMP0091)
    cmake_policy(SET CMP0091 NEW)
endif()

project(bitchord_smtc LANGUAGES CXX)

if(NOT WIN32 OR NOT MSVC)
    message(FATAL_ERROR "bitchord_smtc must be built with MSVC on Windows")
endif()

# C++/WinRT needs C++20 for the standard <coroutine> header on current MSVC.
set(CMAKE_CXX_STANDARD 20)
set(CMAKE_CXX_STANDARD_REQUIRED ON)
set(CMAKE_MSVC_RUNTIME_LIBRARY "MultiThreaded$<$<CONFIG:Debug>:Debug>")

# Visual Studio generators otherwise place DLLs under a configuration-specific Release folder.
# Gradle packages the bridge from this directory, so keep all configurations at its root.
foreach(suffix "" _DEBUG _RELEASE _RELWITHDEBINFO _MINSIZEREL)
    set(CMAKE_LIBRARY_OUTPUT_DIRECTORY${suffix} ${CMAKE_BINARY_DIR})
    set(CMAKE_RUNTIME_OUTPUT_DIRECTORY${suffix} ${CMAKE_BINARY_DIR})
endforeach()

add_library(bitchord_smtc SHARED smtc_jni.cpp)
set_target_properties(bitchord_smtc PROPERTIES PREFIX "")

if(NOT DEFINED ENV{JAVA_HOME})
    message(FATAL_ERROR "JAVA_HOME is required to build the BitChord SMTC JNI bridge")
endif()

target_include_directories(bitchord_smtc PRIVATE
    "$ENV{JAVA_HOME}/include"
    "$ENV{JAVA_HOME}/include/win32"
)

target_link_libraries(bitchord_smtc PRIVATE
    windowsapp
    runtimeobject
    ole32
    uuid
    user32
)

target_compile_options(bitchord_smtc PRIVATE /EHsc /W4)
