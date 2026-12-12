FROM node:24-bookworm-slim AS build
WORKDIR /app
COPY package.json package-lock.json ./
RUN npm ci
COPY . .
ARG VITE_API_BASE_URL=/api/v1
ARG VITE_KIOSK_MACHINE_ID=1
ARG VITE_KIOSK_MACHINE_CODE=SCENT-M001
ENV VITE_API_BASE_URL=$VITE_API_BASE_URL VITE_KIOSK_MACHINE_ID=$VITE_KIOSK_MACHINE_ID VITE_KIOSK_MACHINE_CODE=$VITE_KIOSK_MACHINE_CODE
RUN npm run build

FROM nginx:stable-alpine
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /app/dist/ /usr/share/nginx/html/
EXPOSE 80
