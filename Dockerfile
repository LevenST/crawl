FROM eclipse-temurin:17-jdk

# Install Maven and essential tools
RUN apt-get update && apt-get install -y \
    maven \
    curl \
    git \
    && rm -rf /var/lib/apt/lists/*

# Set working directory
WORKDIR /app

# Copy project files
COPY . .

# Download Maven dependencies (but don't compile)
RUN mvn dependency:go-offline || true

# Default to bash shell
CMD ["/bin/bash"]