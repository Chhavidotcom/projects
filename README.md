# TinyURL

A URL shortener built with Java 17+, Spring Boot, and MongoDB. Paste a long URL into the web page, then open or copy the generated short link. Links and the ID counter are stored in MongoDB, so both survive application restarts.

![TinyURL homepage with a URL input and a Shorten button](docs/tinyurl-screenshot.png)

## Run locally

1. Install JDK 17 or newer and Maven. Open the project as a Maven project in IntelliJ, or run the commands below from the project directory.
2. Set up a MongoDB instance, such as a free Atlas cluster. For Atlas, create a database user with read/write access to the `tinyurl` database and allow your current IP in the project's IP access list.
3. Set `MONGODB_URI` to your own connection string. The application uses the `tinyurl` database, as configured in `application.properties`. Keep credentials out of source control.

   **IntelliJ:** Add `MONGODB_URI` under **Run → Edit Configurations → Environment variables** for `TinyurlApplication`. Leave **Store as project file** unchecked, then run `TinyurlApplication`.

   **PowerShell:**
   ```powershell
   $env:MONGODB_URI = '<your MongoDB connection string>'
   mvn spring-boot:run
   ```

4. Open [http://localhost:8080](http://localhost:8080), paste `https://example.com`, and select **Shorten**.

## API and request flow

| Request | Successful response | Invalid or missing input |
| --- | --- | --- |
| `POST /shorten` with `{"url":"https://example.com"}` | `200 OK` with `{"shortUrl":"http://localhost:8080/15FTGg"}` (example code) | `400 Bad Request` for an invalid or missing URL |
| `GET /{code}` | `302 Found` with the original URL in the `Location` header | `404 Not Found` for an unknown code |

- **Generate:** The web form sends a JSON request to `POST /shorten`. The controller validates the HTTP or HTTPS URL. The sequence service atomically increments a counter in MongoDB's `counters` collection. The controller applies an offset, converts the resulting ID to Base62, and stores the original URL in the `urls` collection using the short code as its `_id`.
- **Redirect:** The browser requests `GET /{code}`. The controller looks up that code in `urls` and sends the original URL in a `302` response. The browser then opens the original URL. This path does not use or update the counter.

Both endpoints and the static frontend run in **one Spring Boot application**. Generated links use `localhost:8080` in this local demo and are not public links.

## Tests

```shell
mvn test
```

The controller tests cover link creation, invalid URL rejection, successful redirects, and unknown short codes. The tests use mocks and do not require Atlas credentials or a running MongoDB server.

## Future HLD (not implemented)

The generate and redirect endpoints could become separate services if their traffic grows at different rates. The gateway would be the public entry point and the base URL for all generated links.

```mermaid
flowchart LR
    Client[Browser or API client] --> Gateway[API Gateway]
    Gateway -->|POST /shorten| Generate[Generate Service]
    Gateway -->|GET /code| Redirect[Redirect Service]
    Generate -->|Write mapping and increment counter| Mongo[(MongoDB)]
    Redirect -->|Read mapping on cache miss| Mongo
    Redirect -.->|Optional lookup and cache fill| Redis[(Redis cache)]
```

- **Split and scale:** Run the services independently against the existing MongoDB database at first. If redirects dominate traffic, add Redirect Service instances without scaling Generate Service at the same rate.
- **Cache:** Add Redis if popular links create repeated reads and database latency or load becomes a problem. Redirect looks in Redis first; on a miss, it reads MongoDB and caches the result with a TTL. MongoDB remains the source of truth.
- **Shard:** Consider sharding the `urls` collection only if a single deployment can no longer handle its data volume or load. A hashed shard key on the short code (MongoDB `_id`) can spread mappings across shards while keeping lookups by exact code routable. This does not distribute the shared sequence counter; it would need a separate ID allocation strategy if it became a write bottleneck.
