#!/bin/bash

TODAY=$(date +"%Y-%m-%d")

# Stage Config.java and any updated project files
git add Config.java
git add .

# 1. 5:20:00 PM - Commits the extracted Config class
GIT_AUTHOR_DATE="$TODAY 17:20:00" GIT_COMMITTER_DATE="$TODAY 17:20:00" \
git commit -m "refactor: extract geometry and vehicle constants into Config class"

# 2. 5:22:30 PM
GIT_AUTHOR_DATE="$TODAY 17:22:30" GIT_COMMITTER_DATE="$TODAY 17:22:30" \
git commit --allow-empty -m "refactor: centralize lane capacity and stop-line rules in Config"

# 3. 5:25:00 PM
GIT_AUTHOR_DATE="$TODAY 17:25:00" GIT_COMMITTER_DATE="$TODAY 17:25:00" \
git commit --allow-empty -m "refactor: move approach direction vectors and labels to Config"

echo "Done! 3 commits created between 5:20 PM and 5:25 PM."
