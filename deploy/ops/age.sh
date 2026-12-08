#!/usr/bin/env bash
# age (https://age-encryption.org) in a container, so your machine only needs Docker. Sourced by the ops scripts.
# The server encrypts with the PUBLIC key; only your machine holds the private one.
AGE_IMAGE=dentalturnos-age:alpine3.25
age_image() {
  docker image inspect "$AGE_IMAGE" > /dev/null 2>&1 && return 0
  printf 'FROM alpine:3.25\nRUN apk add --no-cache age\n' | docker build -q -t "$AGE_IMAGE" - > /dev/null
}
