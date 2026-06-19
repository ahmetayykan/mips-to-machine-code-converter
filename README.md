# MIPS to Machine Code Converter

A Java GUI tool that converts MIPS assembly instructions into machine code (hexadecimal), with support for labels and branch/jump address resolution.

## Features

- Simple GUI built with Java Swing
- Converts common MIPS instructions (add, sub, and, or, sll, srl, addi, andi, beq, bne, blez, bgtz, lw, sw, j, jal) into 32-bit machine code
- Supports labels for branches and jumps, automatically calculating addresses and offsets
- Displays results in a table with memory address and corresponding machine code

## Tech Stack

- Java
- Java Swing (GUI)

## How to Run

1. Make sure you have a Java Development Kit (JDK) installed.
2. Compile the file:

   javac MIPSConverter.java

3. Run the program:

   java MIPSConverter

4. Type or paste MIPS assembly instructions (with labels) into the input box and click "Convert" to see the machine code output.

## Example

Input:

addi $t0, $zero, 5
addi $t1, $zero, 10
add $t2, $t0, $t1

Output: a table showing each instruction's memory address and its corresponding machine code in hexadecimal.