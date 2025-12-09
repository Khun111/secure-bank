# Use the Eclipse temurin alpine official image
FROM eclipse-temurin:21-jdk-alpine

# Create and change to the app directory
WORKDIR /app

# Copy local code to the container image
COPY . ./

# ✅ FIX: Force mvnw to be executable inside Linux
RUN chmod +x mvnw

# ✅ Now your exact command will work
RUN ./mvnw -DoutputFile=target/mvn-dependency-list.log -B -DskipTests clean dependency:list install

# Run the app
CMD ["sh", "-c", "java -jar target/*.jar"]
