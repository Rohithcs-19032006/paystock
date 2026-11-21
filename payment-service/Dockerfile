FROM mcr.microsoft.com/dotnet/sdk:8.0 AS build
WORKDIR /src

COPY payment-service.csproj .
RUN dotnet restore

COPY . .
RUN dotnet publish -c Release -o /app/publish

FROM mcr.microsoft.com/dotnet/aspnet:8.0 AS runtime
WORKDIR /app
RUN apt-get update && apt-get install -y --no-install-recommends curl && rm -rf /var/lib/apt/lists/*
RUN addgroup --system paystock && adduser --system --ingroup paystock paystock
COPY --from=build /app/publish .
USER paystock
EXPOSE 8081
ENTRYPOINT ["dotnet", "PaymentService.dll"]
