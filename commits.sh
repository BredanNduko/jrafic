#!/usr/bin/env bash
# Commits at 4:30, 4:45, 5:00, 5:15 and 5:30 pm, then pushes the branch.

TIMES=("16:30" "16:45" "17:00" "17:15" "17:30")
MSGS=(
  "feat: add window and frame setup"
  "feat: draw background and roads"
  "feat: add dashed centre lines"
  "feat: add Esc key to close the simulation"
  "chore: tidy up road rendering"
)

for i in "${!TIMES[@]}"; do
  target=$(date -d "today ${TIMES[$i]}" +%s)
  now=$(date +%s)
  if [ "$target" -gt "$now" ]; then
    echo "Waiting for ${TIMES[$i]}..."
    sleep $((target - now))
  fi

  git add -A
  if git diff --cached --quiet; then
    echo "${TIMES[$i]}: nothing changed, skipping"
  else
    git commit -m "${MSGS[$i]}"
  fi
done