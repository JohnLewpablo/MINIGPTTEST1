cmake_minimum_required(VERSION 3.22.1)
project(minigpt)

# The llama.cpp source is added by the setup script into /external/llama.cpp.
set(LLAMA_BUILD_TESTS OFF CACHE BOOL "" FORCE)
set(LLAMA_BUILD_EXAMPLES OFF CACHE BOOL "" FORCE)
set(LLAMA_BUILD_SERVER OFF CACHE BOOL "" FORCE)
set(LLAMA_CURL OFF CACHE BOOL "" FORCE)
set(GGML_OPENMP OFF CACHE BOOL "" FORCE)
add_subdirectory(${CMAKE_CURRENT_LIST_DIR}/../../../../external/llama.cpp llama-build)

add_library(minigpt SHARED native-lib.cpp)
find_library(log-lib log)
target_include_directories(minigpt PRIVATE ${CMAKE_CURRENT_LIST_DIR}/../../../../external/llama.cpp/include)
target_link_libraries(minigpt PRIVATE llama ${log-lib})
