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
        SAGA_START["saga.inquiry.started"]
        SAGA_PAY_COMPLETE["saga.payment.completed"]
        SAGA_PAY_FAILED["saga.payment.failed"]
        SAGA_ARR_COMPLETE["saga.arrangement.completed"]
        SAGA_ARR_FAILED["saga.arrangement.failed"]
        SAGA_COMPENSATE["saga.compensate"]
    end

    API_GW -->|"1: POST /api/inquiry/new"| IS
    
    IS -.->|"2: GET /api/products/{productRefId}"| PRS
    IS -.->|"3: POST /api/payments"| PS
    IS -.->|"4: GET /api/customers/by-profile/{profileRefId}"| CS
    IS -->|"SAGA: kafka push"| SAGA_START
    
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
    
    SAGA_START -->|"SAGA: kafka pull"| PS
    SAGA_START -->|"SAGA: kafka pull"| AS
    PS -->|"SAGA: kafka push"| SAGA_PAY_COMPLETE
    PS -->|"SAGA: kafka push"| SAGA_PAY_FAILED
    AS -->|"SAGA: kafka push"| SAGA_ARR_COMPLETE
    AS -->|"SAGA: kafka push"| SAGA_ARR_FAILED
    SAGA_PAY_COMPLETE -->|"SAGA: kafka pull"| IS
    SAGA_PAY_FAILED -->|"SAGA: kafka pull"| IS
    SAGA_ARR_COMPLETE -->|"SAGA: kafka pull"| IS
    SAGA_ARR_FAILED -->|"SAGA: kafka pull"| IS
    IS -->|"SAGA: kafka push"| SAGA_COMPENSATE
    SAGA_COMPENSATE -->|"SAGA: kafka pull"| PS
    SAGA_COMPENSATE -->|"SAGA: kafka pull"| AS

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
    style SAGA_START fill:#FF6B6B
    style SAGA_PAY_COMPLETE fill:#FF6B6B
    style SAGA_PAY_FAILED fill:#FF6B6B
    style SAGA_ARR_COMPLETE fill:#FF6B6B
    style SAGA_ARR_FAILED fill:#FF6B6B
    style SAGA_COMPENSATE fill:#FF6B6B
```


### Текстовая схема (пусть пока будет)

Если вдруг у кого-то диаграмма не отображается, используйте это:

```
┌─────────────────────────────────────────────────────────────┐
│                      API Gateway                            │
└───────────────┬─────────────────────────────────────────────┘
                │
                ├─── POST /api/inquiry ───┐
                └─── GET/PUT /api/inquiry ────┤
                                              │
┌─────────────────────────────────────────────▼────────────────────────┐
│                    Inquiry Service                                   │
│  ✅ Реализовано: REST API, Kafka Consumer, Kafka Producer                            │
│  ✅ Реализовано:                                                  │
│     - REST → Product Service (получение стоимости)                   │
│     - REST → Payment Service (создание платежа после создания заявки)│
│     - REST → Customer Service (проверка клиента)                     │
│     - Kafka → Arrangement Service (добавление в группу)         │
└───────┬──────────────────────────────────────────────────────────────┘
        │
        ├────────────────┐
        │                │
        ▼                ▼
┌───────────────┐  ┌───────────────┐
│Product Service│  │Payment Service│
│✅ Service     │  │✅ REST API    │
│✅ Controller  │  │✅ Kafka       │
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
│  ✅ Controller                              │
│  ✅ Integration → User Profile              │
└───────┬─────────────────────────────────────┘
        │
        └─── ✅ HTTP/Kafka ───┐
                              │
                              ▼
                    ┌──────────────────┐
                    │   User Profile   │
                    │  ✅ REST API     │
                    └──────────────────┘

┌─────────────────────────────────────────────┐
│       Arrangement Service                   │
│  ✅ Service Layer                           │
│  ✅ Controller                              │
│  ✅ Kafka Listener                          │
└─────────────────────────────────────────────┘

┌─────────────────────────────────────────────────────────────────────┐
│                    SAGA Pattern (Choreography)                      │
│  Инициируется Inquiry Service после создания заявки со статусом     │
│  PAYMENT. Координирует создание платежа и резервирование места.     │
└─────────────────────────────────────────────────────────────────────┘
                    │
                    ├─── Inquiry Service инициирует SAGA ───┐
                    │    saga.inquiry.started               │
                    │                                       │
                    ▼                                       ▼
        ┌───────────────────────────┐      ┌───────────────────────────┐
        │    Payment Service        │      │  Arrangement Service      │
        │  ❌ Kafka Consumer        │      │  ❌ Kafka Consumer        │
        │  → Создает платеж         │      │  → Резервирует место      │
        │  → saga.payment.completed │      │  → saga.arrangement.      │
        │  → saga.payment.failed    │      │    completed/failed       │
        └───────┬───────────────────┘      └───────┬───────────────────┘
                │                                   │
                └───────────────┬───────────────────┘
                                │
                                ▼
                    ┌────────────────────────────┐
                    │         Kafka              │
                    │  saga.payment.completed    │
                    │  saga.payment.failed       │
                    │  saga.arrangement.completed│
                    │  saga.arrangement.failed   │
                    └───────┬────────────────────┘
                            │
                            ▼
        ┌─────────────────────────────────┐
        │    Inquiry Service              │
        │  ❌ Kafka Consumer (SAGA)       │
        │  → Координирует завершение      │
        │  → При ошибке: saga.compensate  │
        └───────┬─────────────────────────┘
                │
                ├─── При ошибке ───┐
                │                  │
                ▼                  ▼
        ┌─────────────────────────────┐
        │         Kafka               │
        │    saga.compensate          │
        └───────┬─────────────────────┘
                │
                ├─── Payment Service ────┐
                │    → Откатывает платеж │
                │                        │
                └─── Arrangement Service │
                     → Освобождает место  │
```

## Описание потоков взаимодействия

| № | Откуда | Куда | Тип | Операция                                                              | Формат данных                                                                                 | Статус |
|---|--------|------|-----|-----------------------------------------------------------------------|-----------------------------------------------------------------------------------------------|--------|
| **1** | API Gateway | Inquiry Service | REST API | `POST /api/inquiry` - Создание заявки                                 | `InquiryDataDto` (productRefId, customerRefId, managerRefId, source, comment)                 | ✅ Реализовано |
| **2** | Inquiry Service | Product Service | REST API | Получение стоимости продукта                                          | `GET /api/products/{productRefId}` → `ProductResponse` (price, currency)                      | ✅ Реализовано |
| **3** | Inquiry Service | Payment Service | REST API | Создание платежа после создания заявки                                | `POST /api/payments` → `PaymentDto` (inquiryRefId, amount из Product Service, currency)       | ✅ Реализовано |
| **4** | Inquiry Service | Customer Service | REST API | Проверка существования клиента и получение profileRefId               | `GET /api/customers/by-profile/{profileRefId}` → `CustomerResponse` (profileRefId)            | ✅ Реализовано|
| **5** | Inquiry Service | Arrangement Service | Kafka| Добавление участника в группу после успешной оплаты                   | Kafka: `inquiry.paid`                                                                         | ✅ Реализовано |
| **6** | Payment Service | Kafka | Kafka Producer | Scheduled Task: отправка платежей со статусом RECEIVED на обработку   | Topic: `command.payments.create`, Message: `PaymentDto`                                       | ✅ Реализовано |
| **7** | Payment Service | Kafka | Kafka Listener | Слушает обновления платежей от XPayment Adapter                       | Topic: `command.payments.update`, Message: `PaymentResponse`                                  | ✅ Реализовано |
| **8** | Payment Service | Kafka | Kafka Producer | Отправка уведомления об изменении статуса платежа для Inquiry Service | Topic: `inquiry.payment.status.update`, Message: `InquiryResponse`                            | ✅ Реализовано |
| **9** | Kafka | XPayment Adapter | Kafka Consumer | Получение команды на создание платежа во внешнем провайдере           | Topic: `command.payments.create`, Message: `PaymentRequest`                                   | ✅ Реализовано |
| **10** | XPayment Adapter | External Payment Provider | REST API | Создание платежа во внешнем провайдере                                | `POST /charges` → `ChargeRequest` → `ChargeResponse`                                          | ✅ Реализовано |
| **11** | XPayment Adapter | External Payment Provider | REST API | Получение статуса платежа (Scheduled Task)                            | `GET /charges/{chargeId}` → `ChargeResponse`                                                  | ✅ Реализовано |
| **12** | XPayment Adapter | Kafka | Kafka Producer | Отправка обновления статуса платежа                                   | Topic: `command.payments.update`, Message: `PaymentResponse` (guid, status, transactionRefId) | ✅ Реализовано |
| **13** | Kafka | Payment Service | Kafka Consumer | Получение обновления статуса платежа от XPayment Adapter              | Topic: `command.payments.update`, Message: `PaymentResponse`                                  | ✅ Реализовано |
| **14** | Payment Service | Kafka | Kafka Producer | Отправка уведомления Inquiry Service об изменении статуса платежа     | Topic: `inquiry.payment.status.update`, Message: `InquiryResponse` (inquiryId, paymentStatus) | ✅ Реализовано |
| **15** | Kafka | Inquiry Service | Kafka Consumer | Получение уведомления об изменении статуса платежа                    | Topic: `inquiry.payment.status.update`, Message: `PaymentEvent` (inquiryRefId, paymentStatus) | ✅ Реализовано |
| **16** | Customer Service | User Profile | HTTP | Получение данных пользователя для создания клиента в Customer Service    | HTTP: `GET /user`  Message: profileRefId                                                      | ✅ Реализовано |
| **17** | Arrangement Service | Kafka | Kafka Listener | Слушает события о добавлении участников в группы                      | Topic: `inquiry.paid` Message: profileRefId, productRefId                                                 | ✅ Реализовано |
| **18** | Inquiry Service | Kafka | Kafka Producer | Инициирует SAGA транзакцию | Topic: `saga.inquiry.started`, Message: `SagaInquiryEvent` (inquiryRefId, productRefId, customerRefId, amount, currency) | ❌ Не реализовано |
| **19** | Kafka | Payment Service | Kafka Consumer | Получает событие начала SAGA, создает платеж | Topic: `saga.inquiry.started`, Message: `SagaInquiryEvent` | ❌ Не реализовано |
| **20** | Kafka | Arrangement Service | Kafka Consumer | Получает событие начала SAGA, резервирует место в группе | Topic: `saga.inquiry.started`, Message: `SagaInquiryEvent` | ❌ Не реализовано |
| **21** | Payment Service | Kafka | Kafka Producer | Отправляет событие успешного создания платежа | Topic: `saga.payment.completed`, Message: `SagaPaymentEvent` (inquiryRefId, paymentRefId, status) | ❌ Не реализовано |
| **22** | Payment Service | Kafka | Kafka Producer | Отправляет событие ошибки создания платежа | Topic: `saga.payment.failed`, Message: `SagaPaymentEvent` (inquiryRefId, errorReason) | ❌ Не реализовано |
| **23** | Arrangement Service | Kafka | Kafka Producer | Отправляет событие успешного резервирования места | Topic: `saga.arrangement.completed`, Message: `SagaArrangementEvent` (inquiryRefId, groupRefId, memberRefId) | ❌ Не реализовано |
| **24** | Arrangement Service | Kafka | Kafka Producer | Отправляет событие ошибки резервирования места | Topic: `saga.arrangement.failed`, Message: `SagaArrangementEvent` (inquiryRefId, errorReason) | ❌ Не реализовано |
| **25** | Inquiry Service | Kafka | Kafka Producer | Отправляет команду компенсации при ошибке | Topic: `saga.compensate`, Message: `SagaCompensateEvent` (inquiryRefId, failedStep, reason) | ❌ Не реализовано |
| **26** | Kafka | Payment Service | Kafka Consumer | Получает команду компенсации, откатывает платеж | Topic: `saga.compensate`, Message: `SagaCompensateEvent` | ❌ Не реализовано |
| **27** | Kafka | Arrangement Service | Kafka Consumer | Получает команду компенсации, откатывает резервирование | Topic: `saga.compensate`, Message: `SagaCompensateEvent` | ❌ Не реализовано |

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
**Операция:** `POST /api/inquiry` - создание заявки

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
- При изменении статуса заявки на PAYMENT Inquiry Service запрашивает информацию (стоимость) о продукте
- Получает `ProductResponse` с полями:
  - `price` (BigDecimal) - цена продукта
  - `currency` (String, ISO 4217) - валюта

**Статус:** ✅ Реализовано

---

#### Поток 3: Inquiry Service → Payment Service (через SAGA)
**Операция:** SAGA транзакция - Создание платежа и резервирование места в группе

**Описание:**
- После получения информации о продукте и клиенте, Inquiry Service инициирует SAGA транзакцию
- Inquiry Service отправляет событие `saga.inquiry.started` в Kafka с данными:
  - `inquiryRefId` (UUID) - ссылка на заявку
  - `productRefId` (UUID) - ссылка на продукт
  - `customerRefId` (UUID) - ссылка на клиента
  - `amount` (BigDecimal) - сумма из Product Service (поток 2)
  - `currency` (String) - валюта из Product Service (поток 2)
- Payment Service и Arrangement Service получают событие параллельно
- Payment Service создает платеж со статусом `RECEIVED` в рамках саги
- Arrangement Service резервирует место в группе в рамках саги
- Подробное описание SAGA см. в разделе "SAGA Pattern (Choreography)"

**Статус:** ❌ Не реализовано (SAGA паттерн)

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
**Операция:** `kafka pull` топик  `inquiry.payment.status.update`

**Описание:**
- Inquiry Service получает уведомление об изменении статуса платежа
- Получает `PaymentEvent` с полями:
  - `inquiryRefId` (UUID)
  - `paymentStatus` (enum: APPROVED, DECLINED, NOT_SENT)
- Обновляет статус заявки:
  - `APPROVED` → `Status.PAID`
  - `DECLINED` или другие → `Status.REJECTED`
- Сохраняет изменения в БД

**Статус:** ✅ Реализовано

---

### Этап 3: Customer Onboarding и добавление в группу (после успешной оплаты)

#### Поток 4: Inquiry Service → Customer Service
**Операция:** `GET /api/customers/by-profile/{profileRefId}` - Проверка существования клиента и получение profileRefId

**Описание:**
- После успешной оплаты (статус `PAID`) Inquiry Service проверяет существование клиента
- Получает `CustomerResponse` с полем `profileRefId` - ссылкой на пользователя в User Profile
- Если Customer с таким`profileRefId` отсутствует, инициируется создание пользователя в Customer Service(поток 16)

**Статус:** ✅ Реализовано

---

#### Поток 16: Customer Service → User Profile
**Операция:** `GET /user/{profileRefId}` - Получение данных пользователя для создания клиента в Customer Service

**Описание:**
- Customer Service отправляет запрос на получение данные пользователя в User Profile

**Статус:** ✅ Реализовано

---

#### Поток 5: Inquiry Service → Arrangement Service (через SAGA)
**Описание:**
- Arrangement Service участвует в SAGA транзакции, инициированной Inquiry Service
- При получении события `saga.inquiry.started` резервирует место в группе
- Группа ассоциируется с продуктом (`productRefId` из заявки)
- После успешной оплаты платежа (через обычный процесс обработки) резервирование активируется
- Подробное описание SAGA см. в разделе "SAGA Pattern (Choreography)"

**Статус:** ❌ Не реализовано (SAGA паттерн)

---

#### Поток 17: Kafka → Arrangement Service
**Операция:** `kafka pull` из топика `inquiry.paid`

**Описание:**
- Arrangement Service слушает события о добавлении участников в группы
- Получает данные участника и группы
- Добавляет участника в соответствующую группу обучения

**Статус:** ✅ Реализовано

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
- `inquiryRefId` (String) - UUID заявки
- `paymentStatus` (PaymentStatus из payment-service: RECEIVED, PENDING, DECLINED, APPROVED, NOT_SENT)

**Статус:** ✅ Реализовано

---

#### 3.5. Обновление статуса заявки

**Сервис:** `Inquiry Service`

**Kafka Consumer:** `InquiryConsumerService.consumeInquiry()`

**Описание:**
- Слушает топик `inquiry.payment.status.update`
- Получает `PaymentEvent` с полями:
  - `inquiryRefId` (UUID)
  - `paymentStatus` (enum: APPROVED, DECLINED, NOT_SENT)
- Обновляет статус заявки:
  - `APPROVED` → `Status.PAID`
  - `DECLINED` или другие → `Status.REJECTED`
- Сохраняет изменения в БД

**Kafka Topic:** `inquiry.payment.status.update` (конфигурируется через `PAYMENT_TO_INQUIRY_TOPIC`)

**Message Format:** `PaymentEvent` (JSON)
- `inquiryRefId` (UUID)
- `paymentStatus` (PaymentStatus из inquiry-service: DECLINED, APPROVED, NOT_SENT)

**Статус:** ✅ Реализовано

---

### 4. Customer Onboarding и добавление в группу (не реализовано)

**Согласно задачам:** После успешной оплаты заявки (статус `PAID`) Inquiry Service должен:

1. **Проверить существование клиента в User Profile:**
   - Обратиться к Customer Service для получения информации о клиенте
   - Customer Service хранит `profileRefId` - ссылку на пользователя в User Profile
   - Если пользователь не существует в Customer Service:
     - Customer Service должен запросить данные пользователя в User Profile
     - Customer Service создает нового пользователя

2. **Добавить клиента в учебную группу:**
   - После подтверждения данных о пользователе из Customer Service
   - Inquiry Service инициирует добавление пользователя в LMS (Arrangement Service)
   - Группа ассоциируется с продуктом, который приобрел клиент
   - Используется глобальный идентификатор пользователя из User Profile

**Текущий статус:** ✅ Реализовано

**Ожидаемое поведение:**

#### 4.1. Customer Service → User Profile

**Требования:**
- Customer Service должен запрашивать данные пользователя в User Profile
- Отправлять только минимально необходимые данные
- При ошибке должен быть предусмотрен retry без создания дубликатов

**DoD:**
- Данные пользователя прокинуты в User Profile
- Дубликаты не создаются

#### 4.2. Inquiry Service → Customer Service → User Profile

**Описание:**
- Inquiry Service получает `customerRefId` из заявки
- Вызывает Customer Service: `GET /api/customers/by-profile/{profileRefId}`
- Получает `CustomerResponse` с полем `profileRefId`
- Если пользователь не найден в Customer Service:
  - Customer Service запрашивает данные пользователя в User Profile
  - Создает пользователя в Customer Service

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

---

## Kafka Topics

| Topic Name | Producer | Consumer            | Message Type       | Описание                                                        |
|------------|----------|---------------------|--------------------|-----------------------------------------------------------------|
| `command.payments.create` | Payment Service (Scheduler) | XPayment Adapter    | `PaymentDto`       | Команда на создание платежа во внешнем провайдере               |
| `command.payments.update` | XPayment Adapter | Payment Service     | `PaymentResponse`  | Обновление статуса платежа от провайдера                        |
| `inquiry.payment.status.update` | Payment Service | Inquiry Service     | `InquiryResponse`  | Уведомление об изменении статуса платежа для заявки             |
| `inquiry.payment.status.update` | Payment Service | Inquiry Service     | `PaymentEvent`     | Перевод заявки в статус оплачено                                |
| `inquiry.paid` | Inquiry Service | Arrangement Service | `ArrangementEvent` | Инициирование добавления участника в группу после оплаты заявки |
| `inquiry.paid` | Inquiry Service | Arrangement Service     | `EnrollmentEvent`     | Добавление участника в группу                                   |
| `saga.inquiry.started` | Inquiry Service | Payment Service, Arrangement Service | `SagaInquiryEvent` | Инициация SAGA транзакции |
| `saga.payment.completed` | Payment Service | Inquiry Service | `SagaPaymentEvent` | Успешное создание платежа в рамках саги |
| `saga.payment.failed` | Payment Service | Inquiry Service | `SagaPaymentEvent` | Ошибка создания платежа в рамках саги |
| `saga.arrangement.completed` | Arrangement Service | Inquiry Service | `SagaArrangementEvent` | Успешное резервирование места в группе |
| `saga.arrangement.failed` | Arrangement Service | Inquiry Service | `SagaArrangementEvent` | Ошибка резервирования места в группе |
| `saga.compensate` | Inquiry Service | Payment Service, Arrangement Service | `SagaCompensateEvent` | Команда на компенсацию (откат изменений) |




## Статусы и их переходы

### Inquiry Status

**Описание статусов:**

- **NEW** - заявка только поступила, по ней не ведется работы. Автоматически назначается на Head of Managers при создании.

- **IN_PROGRESS** - ответственный менеджер взял заявку в работу. Менеджер коммуницирует с клиентом, ведет переписку, назначает созвоны, отправляет необходимую информацию.

- **PAYMENT** - менеджер провел работу с заявкой и выставил счет. Ожидается оплата от клиента. На этом этапе должен автоматически создаваться платеж в Payment Service.

- **PAID** - получено подтверждение через Payment Service. Заявка успешно отработана. После этого статуса должен происходить onboarding клиента и добавление в группу обучения.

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


# SAGA Pattern (Choreography)

## Обзор

Взаимодействие между **Inquiry Service**, **Payment Service** и **Arrangement Service** реализовано с использованием паттерна **SAGA (Choreography)**. Это означает, что координация распределенной транзакции происходит через обмен событиями через Kafka, без централизованного оркестратора.

## Принцип работы

### Инициация SAGA

**Inquiry Service** инициирует SAGA транзакцию после создания заявки со статусом `PAYMENT`. Это происходит когда:
- Заявка переведена в статус `PAYMENT` (менеджер выставил счет)
- Получена информация о продукте (цена, валюта)
- Получена информация о клиенте

### Участники SAGA

1. **Inquiry Service** (координатор) - инициирует сагу и отслеживает ее выполнение
2. **Payment Service** - создает платеж в рамках саги
3. **Arrangement Service** - резервирует место в учебной группе в рамках саги

## Поток выполнения SAGA

### Этап 1: Инициация

**Inquiry Service → Kafka: `saga.inquiry.started`**

- Inquiry Service отправляет событие `SagaInquiryEvent` в топик `saga.inquiry.started`
- Содержит:
  - `inquiryRefId` (UUID) - идентификатор заявки и SAGA транзакции
  - `productRefId` (UUID) - идентификатор продукта
  - `customerRefId` (UUID) - идентификатор клиента
  - `amount` (BigDecimal) - сумма платежа
  - `currency` (String) - валюта
  - `sagaId` (UUID) - уникальный идентификатор саги
  - `timestamp` (Timestamp) - время инициации

**Статус:** ❌ Не реализовано

---

### Этап 2: Параллельное выполнение

#### 2.1. Payment Service обрабатывает событие

**Kafka → Payment Service: `saga.inquiry.started`**

- Payment Service получает событие начала саги
- Создает платеж со статусом `RECEIVED`
- После успешного создания:
  - Отправляет событие `saga.payment.completed` в Kafka
- При ошибке:
  - Отправляет событие `saga.payment.failed` в Kafka

**Payment Service → Kafka: `saga.payment.completed`**

Содержит:
- `inquiryRefId` (UUID) - идентификатор заявки
- `paymentRefId` (UUID) - идентификатор созданного платежа
- `status` (PaymentStatus) - статус платежа (RECEIVED)
- `timestamp` (Timestamp) - время выполнения

**Payment Service → Kafka: `saga.payment.failed`**

Содержит:
- `inquiryRefId` (UUID) - идентификатор заявки и саги
- `errorReason` (String) - причина ошибки
- `timestamp` (Timestamp) - время ошибки

**Статус:** ❌ Не реализовано

---

#### 2.2. Arrangement Service обрабатывает событие

**Kafka → Arrangement Service: `saga.inquiry.started`**

- Arrangement Service получает событие начала саги
- Резервирует место в учебной группе, связанной с продуктом (`productRefId`)
- Создает запись `GroupMember` со статусом `RESERVED` (не активный участник)
- После успешного резервирования:
  - Отправляет событие `saga.arrangement.completed` в Kafka
- При ошибке:
  - Отправляет событие `saga.arrangement.failed` в Kafka

**Arrangement Service → Kafka: `saga.arrangement.completed`**

Содержит:
- `inquiryRefId` (UUID) - идентификатор заявки и саги
- `groupRefId` (UUID) - идентификатор группы
- `memberRefId` (UUID) - идентификатор участника (резервирование)
- `timestamp` (Timestamp) - время выполнения

**Arrangement Service → Kafka: `saga.arrangement.failed`**
 - переводит GroupMember в статус CANCELLED

Содержит:
- `inquiryRefId` (UUID) - идентификатор заявки и саги
- `errorReason` (String) - причина ошибки (группа заполнена, продукт не найден и т.д.)
- `timestamp` (Timestamp) - время ошибки

**Статус:** ❌ Не реализовано

---

### Этап 3: Координация и завершение при ошибке

**Inquiry Service** слушает события от обоих сервисов:

- `saga.payment.completed` / `saga.payment.failed`
- `saga.arrangement.completed` / `saga.arrangement.failed`

### Этап 4: Успешное завершение

#### 4.1. Inquiry Service отправляет событие

**Inquiry → Kafka: `inquiry.paid`**
- После регистрации об успешной оплате (`saga.payment.completed`) Inquiry активирует резервирование участника в группе


  ArrangementEvent содержит:
- `inquiryRefId` (UUID)
- `productRefId` (UUID)
- `profileRefId` (UUID)

#### 4.2. Arrangement Service обрабатывает событие
**Kafka → Arrangement Service: `inquiry.paid`**
- Arrangement Service получает событие оплаты заявки
- Переводит `GroupMember` в статус `APPROVED` (активный участник)

#### Сценарий успеха

Если оба сервиса успешно выполнили свои операции:
- Inquiry Service обновляет статус заявки на `PAID`
- Платеж переходит в обычный процесс обработки (через XPayment Adapter)
- Резервирование в Arrangement Service активируется после успешной оплаты через событие оплаты kafka

#### Сценарий ошибки (компенсация)

Если один из сервисов вернул ошибку:

1. **Inquiry Service** отправляет событие компенсации в топик `saga.compensate`

**Inquiry Service → Kafka: `saga.compensate`**

Содержит:
- `sagaId` (UUID) - идентификатор саги
- `inquiryRefId` (UUID) - идентификатор заявки
- `failedStep` (String) - какой шаг провалился (`PAYMENT` или `ARRANGEMENT`)
- `reason` (String) - причина компенсации
- `timestamp` (Timestamp) - время компенсации

2. **Payment Service** получает событие компенсации:
   - Если платеж был создан, откатывает его и переводит в статус `CANCELLED`

3. **Arrangement Service** получает событие компенсации:
   - Если место было зарезервировано, освобождает его (удаляет `GroupMember` или переводит в статус `CANCELLED`)

4. **Inquiry Service** после получения подтверждений компенсации:
   - Обновляет статус заявки на `REJECTED` с причиной
   - Логирует информацию о провале саги

**Статус:** ❌ Не реализовано

---

## Форматы событий

### SagaInquiryEvent

```json
{
  "sagaId": "uuid",
  "inquiryRefId": "uuid",
  "productRefId": "uuid",
  "customerRefId": "uuid",
  "amount": 1000.00,
  "currency": "USD",
  "timestamp": "2024-01-01T12:00:00Z"
}
```

### SagaPaymentEvent

```json
{
  "sagaId": "uuid",
  "inquiryRefId": "uuid",
  "paymentRefId": "uuid",
  "status": "RECEIVED",
  "errorReason": null,
  "timestamp": "2024-01-01T12:00:01Z"
}
```

### SagaArrangementEvent

```json
{
  "sagaId": "uuid",
  "inquiryRefId": "uuid",
  "groupRefId": "uuid",
  "memberRefId": "uuid",
  "errorReason": null,
  "timestamp": "2024-01-01T12:00:01Z"
}
```

### SagaCompensateEvent

```json
{
  "sagaId": "uuid",
  "inquiryRefId": "uuid",
  "failedStep": "PAYMENT",
  "reason": "Payment service unavailable",
  "timestamp": "2024-01-01T12:00:02Z"
}
```

---

## Преимущества хореографии

1. **Отсутствие единой точки отказа** - нет централизованного оркестратора
2. **Слабая связанность** - сервисы общаются только через события
3. **Масштабируемость** - легко добавить новых участников саги
4. **Гибкость** - каждый сервис управляет своей частью транзакции

## Недостатки и ограничения

1. **Сложность отладки** - распределенная логика сложнее отслеживать
2. **Идемпотентность** - необходимо обеспечить идемпотентность обработчиков событий
3. **Временные ограничения** - необходимо обрабатывать таймауты и потерянные события
4. **Последовательность событий** - возможны race conditions при параллельном выполнении

## Рекомендации по реализации

1. **Идемпотентность**: Каждый обработчик должен проверять, не обработано ли уже событие с данным `sagaId`
2. **Таймауты**: Inquiry Service должен иметь таймаут ожидания ответов от участников (например, 30 секунд)
3. **Retry механизм**: При временных ошибках (сетевые проблемы) необходимо реализовать retry с экспоненциальной задержкой
4. **Логирование**: Все события саги должны логироваться для аудита и отладки
5. **Мониторинг**: Необходимо отслеживать метрики успешности/провала саг

---

## Интеграция с существующим потоком

SAGA интегрируется с существующим потоком обработки платежей:

1. **Создание платежа в SAGA** - Payment Service создает платеж со статусом `RECEIVED` в рамках саги
2. **После успешной саги** - платеж переходит в обычный процесс обработки через `command.payments.create`
3. **После успешной оплаты** - Arrangement Service активирует зарезервированное место (переводит `GroupMember` из `RESERVED` в `ACTIVE`)

Это обеспечивает атомарность: либо и платеж создан, и место зарезервировано, либо ничего не создано (компенсация).
