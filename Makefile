.PHONY: all local build

all:
	mvn compile jib:build

local:
	mvn compile jib:dockerBuild

build:
	mvn clean package
