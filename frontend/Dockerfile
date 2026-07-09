ARG DOCKER_REGISTRY=docker.io/library

FROM ${DOCKER_REGISTRY}/node:18-alpine AS builder

WORKDIR /app

COPY package*.json ./

RUN npm config set registry https://mirrors.huaweicloud.com/repository/npm/ && \
    npm ci

COPY . .

RUN npm run build

FROM ${DOCKER_REGISTRY}/nginx:alpine

COPY --from=builder /app/dist /usr/share/nginx/html

COPY nginx.conf /etc/nginx/nginx.conf

EXPOSE 80

CMD ["nginx", "-g", "daemon off;"]