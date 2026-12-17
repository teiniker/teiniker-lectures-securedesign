cmake_minimum_required(VERSION 3.25)

project(hello LANGUAGES CXX)

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED True)

add_executable(hello hello.cpp)

target_compile_options(hello PRIVATE
    -Wall -Wextra -Wpedantic
    -fstack-protector-strong    # Detect stack buffer overflows
    -U_FORTIFY_SOURCE
    -D_FORTIFY_SOURCE=2         # Add checks to unsafe library functions
    -fPIE                       # Position independent code for ASLR
)

target_link_options(hello PRIVATE
    -static-pie                 # No shared libraries needed at runtime
    -Wl,-z,relro,-z,now         # Make relocation data read-only
    -Wl,-z,noexecstack          # Don't execute code on the stack
)
