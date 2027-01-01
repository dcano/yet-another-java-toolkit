# changelog Specification

## Purpose

Tells people who use the toolkit what changed in each released version and whether upgrading requires work on their side, without reading git history.

## Requirements

### Requirement: Every release has a changelog entry
The project README SHALL contain a `## Changelog` section with one entry for every released version, each showing the version number and release date.

#### Scenario: Comparing releases with the changelog
- **WHEN** the release tags are compared with the changelog
- **THEN** every tagged version has an entry with its release date

### Requirement: Newest release first
Changelog entries SHALL be listed in reverse chronological order.

#### Scenario: Reading from the top
- **WHEN** a reader opens the changelog
- **THEN** the first entry is the most recent release

### Requirement: Changes are grouped by category
Each entry SHALL group its changes under `Added`, `Changed`, `Fixed`, or `Breaking Changes`, with one line per change, and SHALL leave out categories that have no changes.

#### Scenario: Release with only additions
- **WHEN** a release contains only new features
- **THEN** its entry has an `Added` heading and no other category headings

### Requirement: Breaking changes are flagged
Changes that require work from consuming services SHALL be listed under `Breaking Changes` and SHALL say what those services have to do.

#### Scenario: Release that raises the required platform
- **WHEN** a release requires consuming services to upgrade a framework
- **THEN** the entry lists it under `Breaking Changes` and names the required upgrade

### Requirement: Snapshots are excluded
The changelog SHALL NOT contain entries for snapshot versions.

#### Scenario: Development version in progress
- **WHEN** the project version is a snapshot
- **THEN** that version has no changelog entry
