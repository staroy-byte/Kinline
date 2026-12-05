# 管理后台前端 + Nginx 反向代理（小程序和管理后台都走 /prod-api/）
FROM node:20.19.5-alpine AS build
WORKDIR /src
COPY admin-ui/ .
RUN --mount=type=cache,target=/root/.npm npm install --no-audit --no-fund && npm run build:prod

FROM nginx:1.27.5-alpine
COPY deploy/nginx/nginx.conf /etc/nginx/nginx.conf
COPY --from=build /src/dist /usr/share/nginx/html
