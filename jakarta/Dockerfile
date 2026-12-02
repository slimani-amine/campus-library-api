# Stage 1: build the WAR with Maven (tests are skipped here: they need a running server)
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -q dependency:go-offline
COPY src ./src
RUN mvn -q -DskipTests package

# Stage 2: run it on WildFly, deployed as ROOT.war so the API is at /api
FROM quay.io/wildfly/wildfly:41.0.1.Final-jdk21
# Server configuration at image build time: PostgreSQL module + LibraryDS datasource,
# Jakarta Security with our own identity store (same script as for a local WildFly)
COPY --chown=jboss:jboss wildfly/configure.cli /tmp/setup/wildfly/configure.cli
COPY --chown=jboss:jboss --from=build /app/target/wildfly/postgresql.jar /tmp/setup/target/wildfly/postgresql.jar
RUN cd /tmp/setup && /opt/jboss/wildfly/bin/jboss-cli.sh --file=wildfly/configure.cli \
    && rm -rf /opt/jboss/wildfly/standalone/configuration/standalone_xml_history /tmp/setup
COPY --from=build /app/target/library.war /opt/jboss/wildfly/standalone/deployments/ROOT.war
EXPOSE 8080 9990
# standalone-full.xml = the Platform profile, which adds the JMS broker (ActiveMQ Artemis)
CMD ["/opt/jboss/wildfly/bin/standalone.sh", "-b", "0.0.0.0", "-bmanagement", "0.0.0.0", "-c", "standalone-full.xml"]
