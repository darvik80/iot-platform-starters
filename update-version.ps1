# Script: update-maven-version.ps1
# Description: Updates the version of a Maven project and all its submodules.
# Usage: .\update-maven-version.ps1 <new-version>

param (
    [Parameter(Mandatory=$true)]
    [string]$NEW_VERSION
)

$OLD_VERSION = & mvn help:evaluate -Dexpression="project.version" -q -DforceStdout

if ([string]::IsNullOrEmpty($NEW_VERSION)) {
    Write-Error "Please specify the new version."
    Write-Output "Usage: .\update-maven-version.ps1 <new-version>"
    exit 1
}

Write-Output "Updating project version from '$OLD_VERSION' to '$NEW_VERSION'"

# Use the Maven Versions Plugin to set the new version recursively
& mvn -N versions:set -DnewVersion="$NEW_VERSION" -DgenerateBackupPoms=false -q

# Update the version in all submodules recursively
$submodules = Get-ChildItem -Path . -Recurse -Directory | Where-Object { Test-Path "$($_.FullName)\pom.xml" }

foreach ($module in $submodules) {
    Set-Location -Path $module.FullName
    Write-Output "Updating module $($module.FullName) to version $NEW_VERSION"
    & mvn versions:set -DnewVersion="$NEW_VERSION" -DgenerateBackupPoms=false -q
    Set-Location ..
}

Write-Output "Version updated successfully to $NEW_VERSION"