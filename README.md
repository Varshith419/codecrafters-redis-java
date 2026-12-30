# Redis Server in Java

A simplified Redis server, built while following
CodeCrafters' "Build Your Own Redis" challenge.

## Features
- Parses commands sent using the Redis protocol (RESP)
- Handles multiple clients (one thread per connection)
- `PING` and `ECHO`
- `SET` (with `PX` expiry) and `GET`
- `RPUSH` to create lists and append elements
- `LRANGE` to read list elements (positive indexes)
- LRANGE to read list elements (negative indexes)

## What I learned
- Communication over TCP sockets in Java
- How requests and replies are encoded in RESP
- Sharing data safely between threads with `ConcurrentHashMap`

## Run
```sh
./your_program.sh
```
