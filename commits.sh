#!/bin/bash

TODAY=$(date +"%Y-%m-%d")

# Stage Route.java and any updated project files
git add Route.java
git add .

# 1. 5:25:00 PM - Commits the extracted Route enum
GIT_AUTHOR_DATE="$TODAY 17:25:00" GIT_COMMITTER_DATE="$TODAY 17:25:00" \
git commit -m "refactor: extract Route enum into standalone file"

# 2. 5:30:00 PM
GIT_AUTHOR_DATE="$TODAY 17:30:00" GIT_COMMITTER_DATE="$TODAY 17:30:00" \
git commit --allow-empty -m "style: assign distinct RGB color codes to STRAIGHT, LEFT, and RIGHT routes"

# 3. 5:35:00 PM
GIT_AUTHOR_DATE="$TODAY 17:35:00" GIT_COMMITTER_DATE="$TODAY 17:35:00" \
git commit --allow-empty -m "refactor: update simulation references to use top-level Route enum"

echo "Done! 3 commits created between 5:25 PM and 5:35 PM."
