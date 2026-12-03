\# Entity Relationship Diagram (ERD)



```mermaid

erDiagram

&#x20;   APP\_USER ||--o| CUSTOMER : has

&#x20;   CUSTOMER ||--o{ ACCOUNT : owns

&#x20;   CUSTOMER ||--o{ ACCOUNT\_APPLICATION : submits

&#x20;   APP\_USER o|--o{ ACCOUNT\_APPLICATION : reviews

&#x20;   CUSTOMER ||--o| CUSTOMER\_KYC : has

&#x20;   CUSTOMER ||--o| KYC\_SUBMISSION\_ACCESS : receives

&#x20;   ACCOUNT ||--o{ BANK\_TRANSACTION : source

&#x20;   ACCOUNT ||--o{ BANK\_TRANSACTION : destination

&#x20;   BANK\_TRANSACTION ||--o| FAILED\_TRANSACTION : failure

&#x20;   BANK\_TRANSACTION ||--o{ TRANSACTION\_AUDIT : audited

&#x20;   APP\_USER o|--o{ TRANSACTION\_AUDIT : performs

&#x20;   APP\_USER ||--o| PASSWORD\_SETUP\_TOKEN : receives



&#x20;   APP\_USER {

&#x20;       bigint user\_id PK

&#x20;       varchar username UK

&#x20;       varchar email UK

&#x20;       varchar role

&#x20;   }



&#x20;   CUSTOMER {

&#x20;       bigint customer\_id PK

&#x20;       bigint user\_id FK

&#x20;       varchar full\_name

&#x20;       varchar phone UK

&#x20;   }



&#x20;   ACCOUNT {

&#x20;       bigint account\_id PK

&#x20;       bigint customer\_id FK

&#x20;       varchar account\_number UK

&#x20;       numeric balance

&#x20;       varchar status

&#x20;   }



&#x20;   ACCOUNT\_APPLICATION {

&#x20;       bigint application\_id PK

&#x20;       bigint customer\_id FK

&#x20;       bigint reviewed\_by FK

&#x20;       varchar status

&#x20;   }



&#x20;   CUSTOMER\_KYC {

&#x20;       bigint kyc\_id PK

&#x20;       bigint customer\_id FK

&#x20;       varchar kyc\_status

&#x20;   }



&#x20;   KYC\_SUBMISSION\_ACCESS {

&#x20;       bigint access\_id PK

&#x20;       bigint customer\_id FK

&#x20;       varchar token\_hash

&#x20;   }



&#x20;   BANK\_TRANSACTION {

&#x20;       bigint transaction\_id PK

&#x20;       bigint from\_account\_id FK

&#x20;       bigint to\_account\_id FK

&#x20;       varchar transaction\_type

&#x20;       numeric amount

&#x20;       varchar status

&#x20;   }



&#x20;   FAILED\_TRANSACTION {

&#x20;       bigint failure\_id PK

&#x20;       bigint transaction\_id FK

&#x20;       text failure\_reason

&#x20;   }



&#x20;   TRANSACTION\_AUDIT {

&#x20;       bigint audit\_id PK

&#x20;       bigint transaction\_id FK

&#x20;       bigint actor\_user\_id FK

&#x20;       varchar action

&#x20;   }



&#x20;   PASSWORD\_SETUP\_TOKEN {

&#x20;       bigint token\_id PK

&#x20;       bigint user\_id FK

&#x20;       varchar token\_hash

&#x20;   }



&#x20;   REGISTRATION\_VERIFICATION {

&#x20;       bigint verification\_id PK

&#x20;       varchar username UK

&#x20;       varchar email UK

&#x20;       varchar otp\_hash

&#x20;   }

```



\*\*Note:\*\* `REGISTRATION\_VERIFICATION` is standalone because the schema does not define a foreign key for it.



