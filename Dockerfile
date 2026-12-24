FROM maven:3.10.3-eclipse-temurin-21@sha256:f730a52ec8fe6a7d1de467e7e06f5dc002691ef6c631ef6b7fb166f56b6e1ba2

RUN useradd --create-home suite && install -d -o suite /suite
USER suite
WORKDIR /suite

COPY --chown=suite pom.xml .
RUN mvn -B -ntp -q dependency:go-offline

COPY --chown=suite src ./src
# go-offline misses the test runner that Surefire picks at run time, so run two test classes that
# need no API. Failures are ignored here because the container runs every test again and reports it.
RUN mvn -B -ntp -q test -Dtest='ContractValidatorTest,RequestBodiesTest' \
        -Dmaven.test.failure.ignore=true \
    && rm -rf target

ENTRYPOINT ["mvn", "-B", "-ntp", "-o", "test"]
