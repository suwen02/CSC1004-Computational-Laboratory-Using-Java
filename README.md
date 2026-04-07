# CSC1004 - Computational Laboratory Using Java

CUHK(SZ) CSC1004 Course Projects  
Course Page: [CSC-1004](https://guiliang.github.io/courses/cuhk-csc-1004/csc_1004.html)

## Project Overview

| Project | Topic | Language | Description |
|---------|-------|----------|-------------|
| Project 1 | Chat Room | Java | Multi-client chat application with server-client architecture |
| Project 2 | Gomoku (Five in a Row) | Java (JavaFX) | Board game with AI opponent, built using JavaFX |
| Project 3 | Snake Game | Python (Tkinter) | Classic snake game with multiple food types |

## Project 1 - Chat Room

A multi-threaded Java chat room application supporting multiple concurrent clients.

- **Server**: Handles multiple client connections using `ConcurrentHashMap` for thread safety, persists chat history to file
- **Client**: Connects to server, supports real-time messaging with timestamps
- Files: `ChatServer.java`, `ChatClient.java`

## Project 2 - Gomoku (Five in a Row)

A Gomoku board game built with JavaFX, featuring an AI opponent.

- **Board**: 20×20 grid with 30px cell size
- **Features**: AI opponent, turn timer (30s), undo support, save/load game
- Files: `GomokuGameFX.java`, `module-info.java`, `hello-view.fxml`

## Project 3 - Snake Game

A classic Snake game implemented in Python using Tkinter.

- **Grid**: 800×800 window with 20px segments
- **Features**: Two food types (+1 and +2 length), max snake length of 8
- File: `PythonSnakeCode.py`

## Scoring

- Java Projects (Project 1 & 2): **50%**
- Python Project (Project 3): **25%**
- Advanced Features: **25%**
