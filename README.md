# AVL & Binary Search Tree System for PCR Test Management

## Overview

This project implements a data management system for PCR tests and patients using Binary Search Tree (BVS) and AVL Tree (self-balancing BST). The system is designed to efficiently store, index, and query large datasets of medical records while also demonstrating the performance differences between a standard binary search tree and a self-balancing AVL tree.

The application works with PCR test data and patient data stored in CSV files. It supports importing these datasets, creating indexes over selected attributes, searching through the records, and comparing the behavior of the used tree structures in practice. The project also includes a graphical user interface built with Swing and benchmarking tools for performance testing.

## Key Features

- Binary Search Tree implementation
- AVL Tree implementation
- Fast search by patient ID
- Fast search by test code
- Search by region and district
- Search by time
- CSV import and export
- Swing GUI
- Benchmarking and performance comparison tools

## Architecture

The project is divided into several logical parts:

- `domain/` – entity classes such as `Person` and `PCRTest`
- `index/` – indexing and search logic
- `io/` – CSV import/export handling
- `app/` – graphical user interface
- `core/` – tree implementations, including:
  - `BVS.java`
  - `AVLStrom.java`

This modular structure keeps the code organized and separates data models, input/output operations, application logic, and user interface components.

## Data Structures

### Binary Search Tree (BST / BVS)

The Binary Search Tree is a simple and widely used structure for storing ordered data. It allows efficient insertion, deletion, and searching on average, but its performance depends heavily on the order of inserted values.

Main characteristics:
- simple implementation
- good average performance
- worst-case time complexity: `O(n)` when the tree becomes unbalanced

### AVL Tree

The AVL Tree is a self-balancing binary search tree. After every insertion or deletion, the tree automatically restores balance using rotations. Thanks to this, its height remains logarithmic.

Main characteristics:
- self-balancing
- guaranteed search, insert, and delete complexity of `O(log n)`
- more stable and predictable performance on large datasets

## Data

The project uses the following CSV files:

persons.csv  
pcr_tests.csv  

Note: The full dataset is reduced in the repository because of GitHub file size limits. Only a representative sample is included for demonstration and testing purposes.


## Dataset Example

The system works with two CSV datasets: one for PCR tests and one for persons.

### PCR Tests (sample)

```csv
datumCas;pacientId;testCode;pracovisko;okres;kraj;vysledok;hodnota;poznamka
2025-09-11T06:28:35;SKP31117992;37392763;1249;234;1;false;31.23;Screening
2025-10-05T06:28:35;SKP77197680;79067502;1277;442;9;false;32.86;Screening
2025-10-28T06:28:35;SKP41404586;66327863;1227;313;6;false;33.95;Screening
2025-09-21T06:28:35;SKP62266779;42168065;1824;287;6;true;33.96;Pozitivny
2025-10-15T06:28:35;SKP18156716;18812594;1404;192;2;true;33.66;Pozitivny
2025-10-01T06:28:35;SKP82404638;32967501;1454;179;8;false;30.88;Screening
2025-10-25T06:28:35;SKP12185123;40195866;1979;316;3;true;26.45;Pozitivny
```
### Persons (sample)
```csv
meno;priezvisko;datum_narodenia;pacient_id
Marek;Kolar;1997-01-27;SKP00001051
Stefan;Olah;1982-03-06;SKP00001468
Lubomir;Balogh;1998-03-20;SKP00001900
Tomas;Nagy;1982-03-05;SKP00003288
Katarina;Vesely;1978-01-01;SKP00003991
Milan;Kolar;1983-04-09;SKP00004814
Igor;Lakatos;1993-07-13;SKP00006104
Zuzana;Toth;1977-06-17;SKP00006399
Peter;Varga;1998-11-10;SKP00008099
Andrea;Balogh;1969-02-19;SKP00009885
Lucia;Cech;1973-04-15;SKP00010712
```

## How to Run

You can run the project in several ways.

Run demo  
run_demo.bat  

Run with Maven  
mvn clean install  
java -jar target/*.jar  

Make sure that Java and Maven are installed and properly configured in your environment before running the project.

## Performance

One of the main goals of this project is to compare the behavior of AVL and BST structures under realistic workloads. The implemented benchmarking tools allow evaluation of:

insertion speed in AVL vs BST  
search speed in AVL vs BST  
influence of balancing on tree height and efficiency  
performance stability on larger datasets  

The results show that the AVL tree usually provides more stable and predictable performance, especially when the dataset grows and the insertion order could cause the regular BST to degrade.

## Tech Stack

Java  
Maven  
Swing  
Custom data structures  
CSV-based data storage  

## Use Cases

This project can be useful in several contexts:

medical data systems  
indexing and search systems  
algorithm comparison projects  
educational demonstrations of data structures  
academic assignments focused on trees and performance optimization  

## Academic Context

This project was developed as part of a university course focused on:

data structures  
algorithms  
performance optimization  

It demonstrates both theoretical and practical understanding of tree-based indexing structures and their application to real-world style datasets.

## 👤 Author

Anatolii Lopatiuk
