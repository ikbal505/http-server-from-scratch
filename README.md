# HTTP Server from Scratch ☕

A multithreaded HTTP/1.1 server written in plain Java using raw sockets — **no frameworks, no libraries.**

I built this to understand what frameworks like Spring Boot do under the hood: how a browser's request actually looks on the wire, how it gets parsed and routed, and how a server handles many clients at the same time.

## Features

- **Raw socket networking** with `ServerSocket` / `Socket`
- **HTTP request parsing**: request line, headers, query string (with URL decoding, so `?name=İkbal` works)
- **Routing** with a `Map`-based router and handlers written as lambdas (similar to Spring's `@GetMapping`)
- **Proper status codes**: `200`, `404`, `405`, `500`
- **HTML and JSON responses** (tiny hand-written JSON writer)
- **Concurrency** with a fixed thread pool (`ExecutorService`), so one slow client doesn't block everyone else
- **Robustness**: read timeouts for idle connections, per-request error handling, graceful shutdown
- **Security**: HTML escaping of user input to prevent XSS

## How it works

```mermaid
flowchart LR
    B[Browser] -->|raw text| A["accept()<br/>main thread"]
    A -->|submit| P[Thread pool<br/>10 workers]
    P --> R[HttpRequest.parse]
    R --> RT[Router]
    RT -->|path match| H[Handler]
    RT -->|no match| NF[404]
    H --> RES[HttpResponse]
    NF --> RES
    RES -->|bytes| B
```

The main thread only accepts connections and hands each one to a worker thread, then immediately goes back to waiting for the next client.

A raw request from the browser looks like this:

```
GET /hello?name=%C4%B0kbal HTTP/1.1
Host: localhost:8080
Accept: text/html
...
(empty line)
```

and the server answers with:

```
HTTP/1.1 200 OK
Content-Type: text/html; charset=UTF-8
Content-Length: 24
Connection: close

<h1>Merhaba İkbal!</h1>
```

## Project structure

| File | Responsibility |
|---|---|
| `Main.java` | Starts the server, defines routes, runs the thread pool |
| `HttpRequest.java` | Parses raw request text into method, path, query params and headers |
| `HttpResponse.java` | Builds the status line, headers and body and writes them to the socket |
| `Router.java` | Maps paths to handlers, returns 404 / 405 / 500 when needed |
| `Handler.java` | Functional interface: `HttpRequest -> HttpResponse` |
| `Json.java` | Minimal JSON writer for flat objects |

## Running it

Requires **Java 17+**.

**IntelliJ IDEA:** open the project and run `Main`.

**Terminal:**
```bash
javac -d out src/*.java
java -cp out Main
```

Then open <http://localhost:8080>.

## Endpoints

| Endpoint | Description |
|---|---|
| `GET /` | Home page with links |
| `GET /hello?name=İkbal` | Personalized greeting (HTML, XSS-safe) |
| `GET /hakkimda` | About page |
| `GET /api/time` | Current time as JSON |
| `GET /api/hello?name=İkbal` | Greeting as JSON |
| `GET /slow` | Waits 5 seconds (used to demonstrate concurrency) |
| anything else | `404 Not Found` |

```bash
$ curl localhost:8080/api/time
{"time": "2026-12-05T01:32:16+03:00", "timezone": "Europe/Istanbul", "unix": 1796423536}
```

## Concurrency demo

`/slow` takes 5 seconds. Send 5 requests at once:

```bash
for i in 1 2 3 4 5; do curl -s localhost:8080/slow > /dev/null & done; wait
```

- **Single-threaded version:** requests are served one after another → **~25 seconds**
- **Thread pool version:** requests are served in parallel → **~5 seconds**

The server log shows different worker threads handling requests:

```
[pool-1-thread-1] GET /slow -> 200 (5001 ms)
[pool-1-thread-3] GET /slow -> 200 (5001 ms)
[pool-1-thread-2] GET / -> 200 (16 ms)
```

## What I learned

- HTTP is just structured text over a TCP socket
- Why `accept()` and `readLine()` are **blocking** calls, and why that forces a server to use threads
- Why a **thread pool** is better than creating a new thread per request
- `Content-Length` counts **bytes**, not characters (`İ` is 2 bytes in UTF-8)
- URL encoding, XSS and why user input must never be trusted
- Separating responsibilities into classes (Single Responsibility Principle) and making the router extensible without modification (Open/Closed Principle)

## Possible improvements

- Support `POST` requests with a request body
- Keep-alive connections
- Serving static files (HTML/CSS/images) from a folder
- Unit tests with JUnit
