# IoT JSON-RPC Starter

Spring Boot starter that provides JSON-RPC 2.0 protocol support for IoT applications.

## Documentation Languages / Документация на разных языках

- [English Documentation](README_en.md) - English version of the documentation
- [Документация на русском языке](README_ru.md) - Русская версия документации

## Overview / Обзор

This library simplifies the implementation of JSON-RPC endpoints in Spring-based IoT applications with both HTTP and WebSocket support. 

Эта библиотека упрощает реализацию конечных точек JSON-RPC в IoT-приложениях на основе Spring с поддержкой как HTTP, так и WebSocket.

## Features / Возможности

- Full JSON-RPC 2.0 specification support / Полная поддержка спецификации JSON-RPC 2.0
- Automatic method registration and dispatching / Автоматическая регистрация и диспетчеризация методов
- WebSocket transport support / Поддержка транспорта WebSocket
- HTTP endpoint support / Поддержка HTTP endpoint'ов
- Annotation-based RPC method declaration / Объявление RPC-методов на основе аннотаций
- Automatic parameter conversion / Автоматическое преобразование параметров
- Spring Boot auto-configuration / Автоконфигурация Spring Boot

## Quick Start / Быстрый старт

### Installation / Установка

Add the dependency to your Maven project / Добавьте зависимость в ваш Maven проект:

```xml
<dependency>
    <groupId>xyz.crearts.iot</groupId>
    <artifactId>iot-json-rpc-starter</artifactId>
    <version>0.0.1-SNAPSHOT</version>
</dependency>
```

### Configuration / Конфигурация

Configure endpoints in your `application.yml` / Настройте endpoint'ы в вашем `application.yml`:

```yaml
jsonrpc:
  websocket:
    enabled: true
    endpoint: /ws-rpc
  http:
    enabled: true
    endpoint: /rpc
```

## License / Лицензия

This project is licensed under the MIT License - see the [LICENSE](LICENSE) file for details.

Этот проект лицензирован по лицензии MIT - смотрите файл [LICENSE](LICENSE) для получения подробной информации.

```mermaid
graph LR;
    subgraph  triggers [Triggers]
        event
        cron
        openapi
    end
    
    subgraph  jobs [Jobs]
        subgraph job1 [job 1]
           step1
           step2
           step3
        end
        subgraph job2 [job 2]
            step4
        end
        subgraph job3 [job 3]
            step5
            step6
        end
    end
    
    subgraph  stages [Stages]
        subgraph stage1
            s-job1
            s-jon2
            s-job3
        end
        subgraph stage2
            s-job4
        end
        subgraph stage3
            s-job5
            s-job6
        end
    end

    job1-->job2
    job1-->job3
    
    stage1-->stage2
    stage2-->stage3

    triggers--->jobs
    triggers--->stages

```