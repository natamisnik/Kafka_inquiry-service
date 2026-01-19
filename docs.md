# Дока

## Визуальная схема взаимодействия

### Mermaid диаграмма

```mermaid
graph TB
    subgraph Gateway["API Gateway"]
        API_GW[API Gateway]
    end

    subgraph CRM
        IS[Inquiry Service]
        PS[Payment Service]
        CS[Customer Service]
        PRS[Product Service]
    end

    subgraph Payment
        XPA[XPayment Adapter]
        EPP[External Payment Provider]
    end

    subgraph LMS
        AS[Arrangement Service]
    end

    subgraph User
        UP[User Profile]
    end

    subgraph Broker["Kafka Topics"]
        CMD_PAY_CREATE["command.payments.create"]
        CMD_PAY_UPDATE["command.payments.update"]
        INQ_PAY_STATUS["inquiry.payment.status.update<br/>(payment_enquiry)"]
        INQ_PAID["inquiry.paid"]
    end

    API_GW -->|"1: POST /api/inquiry/new"| IS
    
    IS -.->|"2: GET /api/products/{productRefId}"| PRS
    IS -.->|"3: POST /api/payments"| PS
    IS -.->|"4: GET /api/customers/{customerRefId}"| CS
    IS -.->|"5: kafka push"| INQ_PAID
    
    PS -->|"6: kafka push"| CMD_PAY_CREATE
    PS -->|"8: kafka push"| INQ_PAY_STATUS
    CMD_PAY_UPDATE -->|"7: kafka pull"| PS
    
    CMD_PAY_CREATE -->|"9: kafka pull"| XPA
    XPA -->|"10: POST /charges"| EPP
    XPA -->|"11: GET /charges/{chargeId}"| EPP
    XPA -->|"12: kafka push"| CMD_PAY_UPDATE
    
    CMD_PAY_UPDATE -->|"13: kafka pull"| PS
    INQ_PAY_STATUS -->|"15: kafka pull"| IS
    
    CS -.->|"16: POST /user/create"| UP
    INQ_PAID -.->|"17: kafka pull"| AS

    style IS fill:#90EE90
    style PS fill:#90EE90
    style CS fill:#90EE90
    style PRS fill:#90EE90
    style UP fill:#90EE90
    style AS fill:#90EE90
    style XPA fill:#90EE90
    style EPP fill:#90EE90
    style CMD_PAY_CREATE fill:#DDA0DD
    style CMD_PAY_UPDATE fill:#DDA0DD
    style INQ_PAY_STATUS fill:#DDA0DD
    style INQ_PAID fill:#DDA0DD
```


### Текстовая схема (пусть пока будет)

Если вдруг у кого-то диаграмма не отображается, используйте это:

```
┌─────────────────────────────────────────────────────────────┐
│                      API Gateway                            │
└───────────────┬─────────────────────────────────────────────┘
                │
                ├─── POST /api/inquiry/new ───┐
                └─── GET/PUT /api/inquiry ────┤
                                              │
┌─────────────────────────────────────────────▼────────────────────────┐
│                    Inquiry Service                                   │
│  ✅ Реализовано: REST API, Kafka Consumer                            │
│  ❌ Не реализовано:                                                  │
│     - REST → Product Service (получение стоимости)                   │
│     - REST → Payment Service (создание платежа после создания заявки)│
│     - REST → Customer Service (проверка клиента)                     │
│     - Kafka/REST → Arrangement Service (добавление в группу)         │
└───────┬──────────────────────────────────────────────────────────────┘
        │
        ├─── ❌ REST ────┐
        │                │
        ▼                ▼
┌───────────────┐  ┌───────────────┐
│Product Service│  │Payment Service│
│✅ Service     │  │✅ REST API    │
│❌ Controller  │  │✅ Kafka       │
└───────────────┘  └─────┬─────────┘
                         │
                         ├─── Scheduled Task ─────┐
                         │ command.payments.create│
                         │                        │
                         ▼                        ▼
                      ┌────────────────────────────┐
                      │         Kafka              │
                      │    (Message Broker)        │
                      └─────┬──────────────────────┘
                            │
                            ├─── command.payments.create ────┐
                            │                                │
                            ▼                                │
        ┌───────────────────────────┐                        │
        │    XPayment Adapter       │                        │
        │  ✅ Kafka Listener        │                        │
        │  ✅ REST Client           │                        │
        └───────┬───────────────────┘                        │
                │                                            │
                ├─── POST /charges ───────┐                  │
                └─── GET /charges/{id} ───┤                  │
                                          │                  │
                    ┌─────────────────────┘                  │
                    │                                        │
                    ▼                                        │
        ┌───────────────────────────┐                        │
        │ External Payment Provider │                        │
        │   (Внешний сервис)        │                        │
        └───────────────────────────┘                        │
                    │                                        │
                    │ (обновление статуса)                   │
                    │                                        │
                    ▼                                        │
        ┌───────────────────────────┐                        │
        │    XPayment Adapter       │                        │
        │  → Отправляет в Kafka:    │                        │
        │    command.payments.update│                        │
        └───────────────────────────┘                        │
                    │                                        │
                    └────────────────────────────────────────┘
                            │
                            ▼
                    ┌────────────────────────────┐
                    │         Kafka              │
                    │    command.payments.update │
                    └───────┬────────────────────┘
                            │
                            ▼
        ┌─────────────────────────────────┐
        │    Payment Service              │
        │  ✅ Kafka Listener              │
        │  → Обновляет платеж в БД        │
        │  → Отправляет в Kafka:          │
        │    inquiry.payment.status.update│
        └───────┬─────────────────────────┘
                │
                ▼
        ┌─────────────────────────────┐
        │         Kafka               │
        │inquiry.payment.status.update│
        └───────┬─────────────────────┘
                │
                ▼
        ┌───────────────────────────┐
        │    Inquiry Service        │
        │  ✅ Kafka Consumer        │
        │  → Обновляет статус заявки│
        └───────────────────────────┘

┌─────────────────────────────────────────────┐
│         Customer Service                    │
│  ✅ Service Layer                           │
│  ❌ Controller                              │
│  ❌ Integration → User Profile              │
└───────┬─────────────────────────────────────┘
        │
        └─── ❌ HTTP/Kafka ───┐
                              │
                              ▼
                    ┌──────────────────┐
                    │   User Profile   │
                    │  ✅ REST API     │
                    └──────────────────┘

┌─────────────────────────────────────────────┐
│       Arrangement Service                   │
│  ✅ Service Layer                           │
│  ❌ Controller                              │
│  ❌ Kafka Listener                          │
└─────────────────────────────────────────────┘
```

## Описание потоков взаимодействия

| № | Откуда | Куда | Тип | Операция | Формат данных | Статус |
|---|--------|------|-----|----------|---------------|--------|
| **1** | API Gateway | Inquiry Service | REST API | `POST /api/inquiry/new` - Создание заявки | `InquiryDataDto` (productRefId, customerRefId, managerRefId, source, comment) | ⚠️ Как так получилось, что урл содержит в себе `new`? |
| **2** | Inquiry Service | Product Service | REST API | Получение стоимости продукта | `GET /api/products/{productRefId}` → `ProductResponse` (price, currency) | ❌ Не реализовано |
| **3** | Inquiry Service | Payment Service | REST API | Создание платежа после создания заявки | `POST /api/payments` → `PaymentDto` (inquiryRefId, amount из Product Service, currency) | ❌ Не реализовано |
| **4** | Inquiry Service | Customer Service | REST API | Проверка существования клиента и получение profileRefId | `GET /api/customers/{customerRefId}` → `CustomerResponse` (profileRefId) | ❌ Не реализовано |
| **5** | Inquiry Service | Arrangement Service | Kafka/REST | Добавление участника в группу после успешной оплаты | Kafka: `inquiry.paid` или REST: `POST /api/groups/{groupId}/members` | ❌ Не реализовано |
| **6** | Payment Service | Kafka | Kafka Producer | Scheduled Task: отправка платежей со статусом RECEIVED на обработку | Topic: `command.payments.create`, Message: `PaymentDto` | ✅ Реализовано |
| **7** | Payment Service | Kafka | Kafka Listener | Слушает обновления платежей от XPayment Adapter | Topic: `command.payments.update`, Message: `PaymentResponse` | ✅ Реализовано |
| **8** | Payment Service | Kafka | Kafka Producer | Отправка уведомления об изменении статуса платежа для Inquiry Service | Topic: `inquiry.payment.status.update`, Message: `InquiryResponse` | ✅ Реализовано |
| **9** | Kafka | XPayment Adapter | Kafka Consumer | Получение команды на создание платежа во внешнем провайдере | Topic: `command.payments.create`, Message: `PaymentRequest` | ✅ Реализовано |
| **10** | XPayment Adapter | External Payment Provider | REST API | Создание платежа во внешнем провайдере | `POST /charges` → `ChargeRequest` → `ChargeResponse` | ✅ Реализовано |
| **11** | XPayment Adapter | External Payment Provider | REST API | Получение статуса платежа (Scheduled Task) | `GET /charges/{chargeId}` → `ChargeResponse` | ✅ Реализовано |
| **12** | XPayment Adapter | Kafka | Kafka Producer | Отправка обновления статуса платежа | Topic: `command.payments.update`, Message: `PaymentResponse` (guid, status, transactionRefId) | ✅ Реализовано |
| **13** | Kafka | Payment Service | Kafka Consumer | Получение обновления статуса платежа от XPayment Adapter | Topic: `command.payments.update`, Message: `PaymentResponse` | ✅ Реализовано |
| **14** | Payment Service | Kafka | Kafka Producer | Отправка уведомления Inquiry Service об изменении статуса платежа | Topic: `inquiry.payment.status.update`, Message: `InquiryResponse` (inquiryId, paymentStatus) | ✅ Реализовано |
| **15** | Kafka | Inquiry Service | Kafka Consumer | Получение уведомления об изменении статуса платежа | Topic: `payment_enquiry` (⚠️ маппится на `inquiry.payment.status.update`), Message: `PaymentEvent` (inquiryRefId, paymentStatus) | ✅ Реализовано |
| **16** | Customer Service | User Profile | HTTP/Kafka | Прокидывание данных пользователя при создании/обновлении клиента | HTTP: `POST /user/create` или Kafka topic, Message: минимально необходимые данные пользователя | ❌ Не реализовано |
| **17** | Arrangement Service | Kafka | Kafka Listener | Слушает события о добавлении участников в группы | Topic: `inquiry.paid` или аналогичный, Message: данные участника и группы | ❌ Не реализовано |

### Легенда статусов

- ✅ **Реализовано** - взаимодействие полностью реализовано и работает
- ❌ **Не реализовано** - взаимодействие требуется, но еще не реализовано
- ⚠️ **Проблема** - реализовано, но есть проблемы (несоответствие форматов/топиков/мнений, наличие `new` в урле и т.д.)

## Обзор системы

Система представляет собой CRM для ведения онлайн-курсов по Java, состоящую из следующих микросервисов:

1. **Inquiry Service** - управление заявками
2. **Payment Service** - управление платежами
3. **XPayment Adapter** - адаптер для внешнего Payment Provider
4. **Customer Service** - управление клиентами
5. **User Profile** - управление профилями пользователей
6. **Arrangement Service** - управление группами и расписанием (LMS)
7. **Product Service** - управление продуктами (продаваемыми курсами)

---

## Основной бизнес-флоу: Создание и обработка заявки

### Этап 1: Создание заявки и инициализация платежа

#### Поток 1: API Gateway → Inquiry Service
**Операция:** `POST /api/inquiry/new` - создание заявки

**Описание:**
- API Gateway отправляет запрос на создание заявки
- Inquiry Service принимает `InquiryDataDto` с полями:
  - `productRefId` (UUID) - ссылка на продукт
  - `customerRefId` (UUID) - ссылка на клиента
  - `managerRefId` (UUID) - ссылка на менеджера (по умолчанию - Head of Managers)
  - `source` (String) - источник заявки (Landing Page, CRM, Telegram)
  - `comment` (String) - комментарий от клиента
- Создает заявку со статусом `NEW`
- Сохраняет в БД

**Статус:** ✅ Реализовано

---

#### Поток 2: Inquiry Service → Product Service
**Операция:** `GET /api/products/{productRefId}` - Получение стоимости продукта

**Описание:**
- После создания заявки Inquiry Service запрашивает информацию (стоимость) о продукте
- Получает `ProductResponse` с полями:
  - `price` (BigDecimal) - цена продукта
  - `currency` (String, ISO 4217) - валюта
  - еще какие-то поля?

**Статус:** ❌ Связь не реализована

---

#### Поток 3: Inquiry Service → Payment Service
**Операция:** `POST /api/payments` - Создание платежа после создания заявки

**Описание:**
- Inquiry Service создает платеж в Payment Service с данными:
  - `inquiryRefId` (UUID) - ссылка на заявку
  - `amount` (BigDecimal) - сумма из Product Service (поток 2)
  - `currency` (String) - валюта из Product Service (поток 2)
- Payment Service создает платеж со статусом `RECEIVED`
- Сохраняет в БД

**Статус:** ❌ Связь не реализована

---

### Этап 2: Обработка платежа (асинхронная)

#### Поток 6: Payment Service → Kafka
**Операция:** `kafka push` в топик `command.payments.create`

**Описание:**
- Scheduled Task (`PaymentProcessorScheduler`) периодически находит платежи со статусом `RECEIVED`
- Отправляет их в Kafka топик `command.payments.create`
- Меняет статус платежа на `PENDING`

**Статус:** ✅ Реализовано

---

#### Поток 9: Kafka → XPayment Adapter
**Операция:** `kafka pull` из топика `command.payments.create`

**Описание:**
- XPayment Adapter получает команду на создание платежа
- Преобразует `PaymentRequest` в `ChargeRequest`
- Вызывает внешний Payment Provider через REST API: `POST /charges` (поток 10)
- Получает ответ `ChargeResponse` с полями:
  - `id` (String) - ID транзакции
  - `status` (enum: PROCESSING, APPROVED, DECLINED, FAILED)
- Если статус `PROCESSING`, добавляет платеж в очередь отслеживания

**Статус:** ✅ Реализовано

---

#### Поток 10: XPayment Adapter → External Payment Provider
**Операция:** `POST /charges` - Создание платежа во внешнем провайдере

**Описание:**
- XPayment Adapter отправляет запрос на создание платежа
- Получает ответ с ID транзакции и статусом

**Статус:** ✅ Реализовано

---

#### Поток 11: XPayment Adapter → External Payment Provider
**Операция:** `GET /charges/{chargeId}` - Получение статуса платежа (Scheduled Task)

**Описание:**
- Scheduled Task (`PaymentManager.updatePaymentStatus()`) периодически проверяет статус платежей
- Вызывает Payment Provider для получения актуального статуса
- Если статус изменился (не PROCESSING), отправляет обновление в Kafka (поток 12)

**Статус:** ✅ Реализовано

---

#### Поток 12: XPayment Adapter → Kafka
**Операция:** `kafka push` в топик `command.payments.update`

**Описание:**
- XPayment Adapter отправляет обновление статуса платежа
- Формат: `PaymentResponse` (guid, status, transactionRefId)

**Статус:** ✅ Реализовано

---

#### Поток 7: Kafka → Payment Service
**Операция:** `kafka pull` из топика `command.payments.update`

**Описание:**
- Payment Service получает обновление статуса платежа от XPayment Adapter
- Обновляет платеж в БД (статус, transactionRefId)
- Преобразует `PaymentDto` в `InquiryResponse`
- Отправляет уведомление в Kafka (поток 8)

**Статус:** ✅ Реализовано

---

#### Поток 8: Payment Service → Kafka
**Операция:** `kafka push` в топик `inquiry.payment.status.update`

**Описание:**
- Payment Service отправляет уведомление об изменении статуса платежа для Inquiry Service
- Формат: `InquiryResponse` (inquiryId, paymentStatus)

**Статус:** ✅ Реализовано

---

#### Поток 15: Kafka → Inquiry Service
**Операция:** `kafka pull` из топика `payment_enquiry` (маппится на `inquiry.payment.status.update`)

**Описание:**
- Inquiry Service получает уведомление об изменении статуса платежа
- Получает `PaymentEvent` с полями:
  - `inquiryRefId` (UUID)
  - `paymentStatus` (enum: APPROVED, DECLINED, NOT_SENT)
- Обновляет статус заявки:
  - `APPROVED` → `Status.PAID`
  - `DECLINED` или другие → `Status.REJECTED`
- Сохраняет изменения в БД

**Статус:** ✅ Реализовано (⚠️ топики?)

---

### Этап 3: Customer Onboarding и добавление в группу (после успешной оплаты)

#### Поток 4: Inquiry Service → Customer Service
**Операция:** `GET /api/customers/{customerRefId}` - Проверка существования клиента и получение profileRefId

**Описание:**
- После успешной оплаты (статус `PAID`) Inquiry Service проверяет существование клиента
- Получает `CustomerResponse` с полем `profileRefId` - ссылкой на пользователя в User Profile
- Если `profileRefId` отсутствует, инициирует создание пользователя (поток 16)

**Статус:** ❌ Не реализовано

---

#### Поток 16: Customer Service → User Profile
**Операция:** `POST /user/create` - Прокидывание данных пользователя

**Описание:**
- Customer Service прокидывает минимально необходимые данные пользователя в User Profile
- Использует HTTP (non-persistent) или асинхронную коммуникацию
- При ошибке предусмотрен retry без создания дубликатов

**Статус:** ❌ Не реализовано

---

#### Поток 5: Inquiry Service → Arrangement Service
**Операция:** Kafka топик `inquiry.paid` или REST `POST /api/groups/{groupId}/members` - Добавление участника в группу

**Описание:**
- После подтверждения данных о пользователе Inquiry Service инициирует добавление в группу
- Группа ассоциируется с продуктом (`productRefId` из заявки)
- Используется `profileRefId` (глобальный идентификатор пользователя) из Customer Service

**Статус:** ❌ Не реализовано

---

#### Поток 17: Kafka → Arrangement Service
**Операция:** `kafka pull` из топика `inquiry.paid`

**Описание:**
- Arrangement Service слушает события о добавлении участников в группы
- Получает данные участника и группы
- Добавляет участника в соответствующую группу обучения

**Статус:** ❌ Не реализовано

---

### 3. Обработка платежа (асинхронная)

#### 3.1. Отправка платежа на обработку

**Сервис:** `Payment Service`

**Механизм:** Scheduled Task (`PaymentProcessorScheduler`)

**Описание:**
- Периодически (каждые 10 секунд по умолчанию) находит все платежи со статусом `RECEIVED`
- Отправляет их в Kafka топик `command.payments.create`
- Меняет статус платежа на `PENDING`

**Статус:** ✅ Реализовано

**Kafka Topic:** `command.payments.create`

**Message Format:** `PaymentDto` (JSON)

---

#### 3.2. Обработка платежа внешним провайдером

**Сервис:** `XPayment Adapter`

**Kafka Consumer:** `KafkaReceiver.listenPaymentCreateTopic()`

**Описание:**
- Слушает топик `command.payments.create`
- Преобразует `PaymentRequest` в `ChargeRequest`
- Вызывает внешний Payment Provider через REST API: `POST /charges`
- Получает ответ `ChargeResponse` с полями:
  - `id` (String) - ID транзакции
  - `status` (enum: PROCESSING, APPROVED, DECLINED, FAILED)
- Если статус `PROCESSING`, добавляет платеж в очередь отслеживания
- Отправляет результат в Kafka топик `command.payments.update`

**Статус:** ✅ Реализовано

**Kafka Topic (out):** `command.payments.update`

**Message Format:** `PaymentResponse` (JSON)

**Внешний сервис:** Payment Provider (REST API)
- URL: настраивается через `app.payment-provider.url`
- Аутентификация: Basic Auth + кастомный заголовок

---

#### 3.3. Отслеживание статуса платежа

**Сервис:** `XPayment Adapter`

**Механизм:** Scheduled Task (`PaymentManager.updatePaymentStatus()`)

**Описание:**
- Периодически (каждые 60 секунд по умолчанию) проверяет статус платежей в очереди отслеживания
- Вызывает Payment Provider: `GET /charges/{chargeId}`
- Если статус изменился (не PROCESSING), отправляет обновление в топик `command.payments.update`
- Удаляет платеж из очереди отслеживания

**Статус:** ✅ Реализовано

---

#### 3.4. Обновление платежа в Payment Service

**Сервис:** `Payment Service`

**Kafka Consumer:** `KafkaReceiver.listenPaymentUpdateTopic()`

**Описание:**
- Слушает топик `command.payments.update` (получает обновления от XPayment Adapter)
- **Обновляет платеж в БД** (статус, transactionRefId)
- Преобразует `PaymentDto` в `InquiryResponse`
- **Отправляет уведомление в топик `inquiry.payment.status.update`** для Inquiry Service

**Kafka Topic (out):** `inquiry.payment.status.update`

**Message Format:** `InquiryResponse` (JSON)
- `inquiryId` (String) - UUID заявки (маппится из `inquiryRefId`)
- `paymentStatus` (PaymentStatus из payment-service: RECEIVED, PENDING, DECLINED, APPROVED, NOT_SENT)

**Проблема формата сообщения:**
- Payment Service отправляет `InquiryResponse` с полями:
  - `inquiryId` (String)
  - `paymentStatus` (PaymentStatus из payment-service)
- Inquiry Service ожидает `PaymentEvent` с полями:
  - `inquiryRefId` (UUID)
  - `paymentStatus` (PaymentStatus из inquiry-service)
- **Синхронизация либо @JsonAlias**

**Статус:** ❌ Не реализовано

---

#### 3.5. Обновление статуса заявки

**Сервис:** `Inquiry Service`

**Kafka Consumer:** `InquiryConsumerService.consumeInquiry()`

**Описание:**
- Слушает топик `payment_enquiry` (маппится на `inquiry.payment.status.update`)
- Получает `PaymentEvent` с полями:
  - `inquiryRefId` (UUID)
  - `paymentStatus` (enum: APPROVED, DECLINED, NOT_SENT)
- Обновляет статус заявки:
  - `APPROVED` → `Status.PAID`
  - `DECLINED` или другие → `Status.REJECTED`
- Сохраняет изменения в БД

**Kafka Topic:** `payment_enquiry` (конфигурируется через `PAYMENT_TO_INQUIRY_TOPIC`)

**Message Format:** `PaymentEvent` (JSON)
- `inquiryRefId` (UUID)
- `paymentStatus` (PaymentStatus из inquiry-service: DECLINED, APPROVED, NOT_SENT)

**Проблемы:**
1. **Несоответствие названий топиков:**
   - Payment Service отправляет в: `inquiry.payment.status.update`
   - Inquiry Service слушает: `payment_enquiry` (из переменной окружения)
   - **Необходимо проверить соответствие названий топиков!**

2. **Несоответствие форматов сообщений:**
   - Payment Service отправляет: `InquiryResponse` (inquiryId: String, paymentStatus: PaymentStatus из payment-service)
   - Inquiry Service ожидает: `PaymentEvent` (inquiryRefId: UUID, paymentStatus: PaymentStatus из inquiry-service)
   - **Требуется маппинг или унификация форматов!**

3. **Несоответствие enum PaymentStatus:**
   - Payment Service использует: RECEIVED, PENDING, DECLINED, APPROVED, NOT_SENT
   - Inquiry Service использует: DECLINED, APPROVED, NOT_SENT
   - **Нужен маппинг статусов**

**Статус:** ❌ Не реализовано

---

### 4. Customer Onboarding и добавление в группу (не реализовано)

**Согласно задачам:** После успешной оплаты заявки (статус `PAID`) Inquiry Service должен:

1. **Проверить существование клиента в User Profile:**
   - Обратиться к Customer Service для получения информации о клиенте
   - Customer Service хранит `profileRefId` - ссылку на пользователя в User Profile
   - Если `profileRefId` отсутствует или пользователь не существует в User Profile:
     - Inquiry Service инициирует создание нового пользователя в User Profile
     - Customer Service должен прокинуть данные пользователя в User Profile

2. **Добавить клиента в учебную группу:**
   - После подтверждения данных о пользователе из Customer Service
   - Inquiry Service инициирует добавление пользователя в LMS (Arrangement Service)
   - Группа ассоциируется с продуктом, который приобрел клиент
   - Используется глобальный идентификатор пользователя из User Profile

**Текущий статус:** ❌ Не реализовано

**Ожидаемое поведение:**

#### 4.1. Customer Service → User Profile

**Требования:**
- Customer Service должен прокидывать данные пользователя в User Profile
- Отправлять только минимально необходимые данные
- Использовать HTTP (non-persistent) или асинхронную коммуникацию
- Тип коммуникации должен быть согласован с User Profile
- При ошибке должен быть предусмотрен retry без создания дубликатов

**DoD:**
- Данные пользователя прокинуты в User Profile
- Дубликаты не создаются

#### 4.2. Inquiry Service → Customer Service → User Profile

**Описание:**
- Inquiry Service получает `customerRefId` из заявки
- Вызывает Customer Service: `GET /api/customers/{customerRefId}`
- Получает `CustomerResponse` с полем `profileRefId`
- Если `profileRefId` отсутствует или пользователь не найден в User Profile:
  - Создает пользователя в User Profile через Customer Service
  - Customer Service прокидывает данные в User Profile

#### 4.3. Inquiry Service → Arrangement Service

**Описание:**
- После подтверждения существования пользователя в User Profile
- Inquiry Service отправляет запрос в Arrangement Service для добавления участника в группу
- Группа определяется по продукту (`productRefId` из заявки)
- Используется `profileRefId` (глобальный идентификатор пользователя) из Customer Service

**Kafka/REST API:**
- Согласно документации Arrangement Service, добавление участника может происходить:
  - Асинхронно через Kafka топик (интеграционный сценарий)
  - Синхронно через REST API (административный сценарий)

**Домен Arrangement Service:**
- `Group` - группа обучения
- `GroupMember` - участник группы
  - `guid` (UUID) - идентификатор участника
  - `group` (Group) - ссылка на группу
  - `memberGuid` (UUID) - ссылка на пользователя из User Profile (глобальный идентификатор)

**DoD:**
- Клиент существует в базе данных клиентов (подтверждено Customer Service)
- Клиент добавлен в учебную группу в LMS (Arrangement Service)

**Рекомендация:** 
- Реализовать REST клиент в Inquiry Service для вызова Customer Service
- Реализовать интеграцию Customer Service → User Profile
- Реализовать Kafka producer в Inquiry Service для отправки события `inquiry.paid`
- Реализовать Kafka listener в Arrangement Service для добавления участника в группу


---

## Kafka Topics **TODO**

| Topic Name | Producer | Consumer | Message Type | Описание |
|------------|----------|----------|--------------|----------|
| `command.payments.create` | Payment Service (Scheduler) | XPayment Adapter | `PaymentDto` | Команда на создание платежа во внешнем провайдере |
| `command.payments.update` | XPayment Adapter | Payment Service | `PaymentResponse` | Обновление статуса платежа от провайдера |
| `inquiry.payment.status.update` | Payment Service | Inquiry Service | `InquiryResponse` | Уведомление об изменении статуса платежа для заявки |
| `payment_enquiry` | Payment Service | Inquiry Service | `PaymentEvent` | **⚠️ Проблема:** Должен маппиться на `inquiry.payment.status.update` |




## Статусы и их переходы

### Inquiry Status

**Описание статусов:**

- **NEW** - заявка только поступила, по ней не ведется работы. Автоматически назначается на Head of Managers при создании.

- **IN_PROGRESS** - ответственный менеджер взял заявку в работу. Менеджер коммуницирует с клиентом, ведет переписку, назначает созвоны, отправляет необходимую информацию.

- **PAYMENT** - менеджер провел работу с заявкой и выставил счет. Ожидается оплата от клиента. На этом этапе должен автоматически создаваться платеж в Payment Service.

- **PAID** - менеджер подтвердил оплату от клиента или получено подтверждение через Payment Service. Заявка успешно отработана. После этого статуса должен происходить onboarding клиента и добавление в группу обучения.

- **REJECTED** - менеджер получил отказ в процессе продажи. Может быть установлен из любого статуса (процесс не линейный). Например, клиент узнал стоимость и отказался - заявка переводится в статус "дорого" (REJECTED с причиной).

**Граф переходов:**
```
NEW → IN_PROGRESS → PAYMENT → PAID
  │                    │
  └────────────────────┴────→ REJECTED
```

**Важно:** Процесс не линейный. Менеджер может переместить заявку из "IN_PROGRESS" в "REJECTED", минуя стадию "PAYMENT".

### Payment Status (Payment Service)
```
RECEIVED → PENDING → APPROVED
          │         │
          └─────────┴────→ DECLINED
          │
          └──────────────→ NOT_SENT
```

**Матрица переходов:**
- `RECEIVED` → `PENDING` ✅
- `PENDING` → `APPROVED` ✅
- `PENDING` → `DECLINED` ✅
- `PENDING` → `NOT_SENT` ✅
- `APPROVED` → `APPROVED` ✅ (без изменений)
- `DECLINED` → `DECLINED` ✅ (без изменений)


# SAGA (TODO: discuss)
