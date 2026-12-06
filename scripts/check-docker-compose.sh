#!/usr/bin/env bash
# PG-47: checks that the whole app started with "docker compose up" works.
# Run it after "docker compose up -d --build", from any folder:
#     bash scripts/check-docker-compose.sh
# It ends with exit code 0 if everything is right, or 1 with a message if something fails.

BASE_URL="http://localhost:8080"

echo "Waiting until the app answers on $BASE_URL ..."
app_is_ready="no"
for attempt in $(seq 1 60); do
  if curl --silent --fail "$BASE_URL/api/videos" > /dev/null; then
    app_is_ready="yes"
    break
  fi
  sleep 10
done
if [ "$app_is_ready" = "no" ]; then
  echo "FAIL: the app did not answer in 10 minutes"
  exit 1
fi

# 1. The API gives the videos of the store
videos=$(curl --silent --fail "$BASE_URL/api/videos")
if [ "$videos" = "[]" ]; then
  echo "FAIL: the API gives no videos (were the videos of the store loaded?)"
  exit 1
fi
echo "OK: the API gives the videos"

# 2. The same server gives the built frontend (the React page)
home_page=$(curl --silent --fail "$BASE_URL/")
if ! echo "$home_page" | grep --quiet '<div id="root">'; then
  echo "FAIL: the home page is not the built frontend"
  exit 1
fi
echo "OK: the home page is the built frontend"

# 3. The video file of the first video can be downloaded
first_id=$(echo "$videos" | grep --only-matching '"id":[0-9]*' | head -n 1 | cut -d ':' -f 2)
details=$(curl --silent --fail "$BASE_URL/api/videos/$first_id")
video_url=$(echo "$details" | grep --only-matching '"videoUrl":"[^"]*"' | cut -d '"' -f 4)
if ! curl --silent --fail --head "$BASE_URL$video_url" > /dev/null; then
  echo "FAIL: the video file $video_url cannot be downloaded"
  exit 1
fi
echo "OK: the video file $video_url can be downloaded"

echo "Everything works"
