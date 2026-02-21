# mini-redis (educational build)

This project is a compact, single-file Java implementation of a Redis-like
in-memory key-value store.

It is intentionally small and readable, focused on clarity over completeness.

---

## What it supports

- String key → String value
- Optional TTL (seconds)
- Auto-expiry cleanup thread
- Atomic increment (INCR)
- Snapshot persistence via serialization
- Simple interactive CLI

---

## Running it

Compile:

    javac MiniRedis.java

Start:

    java MiniRedis

---

## Commands

SET key value  
SET key value ttlSeconds  
GET key  
DEL key  
INCR key  
SAVE  
EXIT  

TTL is defined in seconds.

Example:

    SET visits 10
    INCR visits
    GET visits

---

## Storage model

Internally:

- `ConcurrentHashMap<String, Entry>`
- Each Entry stores:
  - value
  - expiration timestamp

Expired keys are lazily removed on access and periodically cleaned
by a background daemon thread.

---

## Persistence model

A simple snapshot mechanism writes the entire map to disk
using Java object serialization.

This is NOT production-safe and is purely for learning purposes.

---

## Why build this?

- Understand how in-memory databases work
- Practice concurrency fundamentals
- Implement TTL logic manually
- Explore basic system design ideas
