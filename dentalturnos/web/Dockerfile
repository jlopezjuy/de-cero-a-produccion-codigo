# syntax=docker/dockerfile:1
# Build the Angular app, then serve the static files with Nginx (unprivileged, port 8080).

FROM node:24-alpine AS build
WORKDIR /src
COPY package.json package-lock.json ./
RUN --mount=type=cache,target=/root/.npm npm ci
COPY . .
RUN npm run build

FROM nginxinc/nginx-unprivileged:stable-alpine
COPY --chmod=644 nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build --chmod=755 /src/dist/web/browser /usr/share/nginx/html
EXPOSE 8080
