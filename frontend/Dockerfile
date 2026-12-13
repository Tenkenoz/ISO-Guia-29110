FROM node:22-alpine AS build
WORKDIR /app
COPY package*.json ./
RUN npm ci
COPY . .
RUN npm run build

# Imagen no privilegiada: nginx escucha en 8080 y corre con el usuario nginx.
FROM nginxinc/nginx-unprivileged:1.27-alpine
COPY --from=build /app/dist /usr/share/nginx/html
# La imagen ya corre como uid 101; se declara explícitamente para que el
# Dockerfile sea verificable por escáneres de configuración.
USER 101
EXPOSE 8080
