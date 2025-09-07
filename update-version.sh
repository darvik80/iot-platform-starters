#!/bin/bash

# Script: update-maven-version.sh
# Description: Updates the version of a Maven project and all its submodules.
# Usage: ./update-maven-version.sh <new-version>

set -euo pipefail # Exit on error, undefined variable, or pipe failure

NEW_VERSION="$1"
OLD_VERSION=$(mvn help:evaluate -Dexpression=project.version -q -DforceStdout)

# Check if the new version was provided
if [ -z "$NEW_VERSION" ]; then
    echo "Error: Please specify the new version."
    echo "Usage: $0 <new-version>"
    exit 1
fi

echo "Updating project version from '$OLD_VERSION' to '$NEW_VERSION'"

# Use the Maven Versions Plugin to set the new version recursively
# -N: non-recursive, only update the current project (the parent POM)
# This command updates the parent POM's version and all child module's <parent> version.
mvn -N versions:set -DnewVersion="$NEW_VERSION" -DgenerateBackupPoms=false -q

# Update the version in all submodules recursively
for MODULE in $(find . -type d -name "pom.xml" | sed 's/\/pom\.xml$//'); do
    pushd "$MODULE"
    echo "Updating module $MODULE to version $NEW_VERSION"
    mvn versions:set -DnewVersion="$NEW_VERSION" -DgenerateBackupPoms=false -q
    popd
done

echo "Version updated successfully to $NEW_VERSION"