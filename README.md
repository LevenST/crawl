# Web Scraper Application

A Spring Boot-based web scraping application that crawls websites, extracts article information, and stores the data for later analysis. The application features configurable crawling policies, robots.txt compliance, article classification, and both manual and scheduled crawling capabilities.

## Features

- **Web Crawling**: Recursive web crawling with configurable depth and article limits
- **Article Classification**: Intelligent article detection and classification
- **Robots.txt Compliance**: Respects robots.txt rules for ethical web scraping
- **Flexible Storage**: Supports both file-based (JSON) and database (H2) storage
- **Scheduled Crawling**: Automated crawling with configurable schedules
- **REST API**: Manual crawl triggering via HTTP endpoints
- **Configurable Policies**: Customizable crawling behavior with depth and article limits


## Quick Start

### Prerequisites

- Java 17 or higher
- Maven 3.6+

### Installation

1. Clone the repository:
   ```bash
   git clone <repository-url>
   cd scrape
   ```

2. Build the project:
   ```bash
   ./mvnw clean install
   ```

3. Run the application:
   ```bash
   ./mvnw spring-boot:run
   ```

The application will start on `http://localhost:8080`

## Configuration

### Application Properties

The application uses `src/main/resources/application.properties`:

```properties
spring.application.name=scrape
spring.profiles.active=file

# H2 Database configuration (when using database storage)
spring.datasource.url=jdbc:h2:file:./articles
spring.datasource.driverClassName=org.h2.Driver
spring.datasource.username=sa
spring.datasource.password=
spring.jpa.database-platform=org.hibernate.dialect.H2Dialect
spring.jpa.hibernate.ddl-auto=update
```

### Storage Options

The application supports two storage modes:

- **File Mode** (`spring.profiles.active=file`): Stores articles in `articles.json`
- **Database Mode** (`spring.profiles.active=database`): Stores articles in H2 database

## API Usage

### Manual Crawling

**POST** `/api/crawler/crawl`

Trigger a manual crawl with custom parameters:

```json
{
  "startUrl": "https://example.com",
  "maxArticles": 50,
  "maxDepth": 3,
  "firstCrawl": true
}
```

**Parameters:**
- `startUrl` (required): The URL to start crawling from
- `maxArticles` (optional): Maximum number of articles to collect
- `maxDepth` (optional): Maximum crawling depth
- `firstCrawl` (optional): Whether this is the first crawl (affects robots.txt handling)

**Response:**
Returns a list of crawled articles with their URLs and titles.

### Example cURL Request

```bash
curl -X POST http://localhost:8080/api/crawler/crawl \
  -H "Content-Type: application/json" \
  -d '{
    "startUrl": "https://bbc.co.uk/news",
    "maxArticles": 10,
    "maxDepth": 2,
    "firstCrawl": false
  }'
```

## Crawl Policies

The application supports flexible crawling policies:

- **Article Limit**: Stop after collecting a specified number of articles
- **Depth Limit**: Limit the crawling depth from the starting URL
- **Combined Limits**: Use both article and depth limits together
- **First Crawl Flag**: Special handling for initial crawl runs

## Data Storage

### Article Structure

```json
{
  "id": 1,
  "url": "https://example.com/article",
  "title": "Article Title"
}
```

### Storage Locations

- **File Mode**: `articles.json` in the project root
- **Database Mode**: H2 database file `./articles.mv.db`

## Scheduled Crawling

The application includes automatic scheduled crawling capabilities. The scheduler can be configured to run crawls at specified intervals.

## Robots.txt Compliance

The application respects robots.txt files to ensure ethical web scraping:

- Fetches and parses robots.txt from target domains
- Checks URL permissions before crawling
- Handles first crawl scenarios appropriately

## Development

### Building

```bash
./mvnw clean compile
```

### Testing

```bash
./mvnw test
```

### Packaging

```bash
./mvnw clean package
```

The executable JAR will be created in the `target/` directory.

## Monitoring and Logs

The application provides console logging for:
- Crawl progress and statistics
- Robots.txt compliance status
- Article classification results
- Error handling and exceptions

## Contributing

1. Fork the repository
2. Create a feature branch (`git checkout -b feature/amazing-feature`)
3. Commit your changes (`git commit -m 'Add some amazing feature'`)
4. Push to the branch (`git push origin feature/amazing-feature`)
5. Open a Pull Request

## License

This project is licensed under the MIT License - see the LICENSE file for details.

## Disclaimer

This web scraping tool should be used responsibly and in compliance with:
- Website terms of service
- Robots.txt directives  
- Applicable laws and regulations
- Ethical web scraping practices

Always ensure you have permission to scrape websites and respect rate limits to avoid overwhelming target servers. 