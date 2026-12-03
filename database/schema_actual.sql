--
-- PostgreSQL database dump
--

\restrict XRIbzkfDiv4wVHTtZ8AJz6fKC4lfhajkTl6VKwNuzOUcEhf0fxBsyPrQYAPOhRU

-- Dumped from database version 19.0
-- Dumped by pg_dump version 19.0

SET statement_timeout = 0;
SET lock_timeout = 0;
SET idle_in_transaction_session_timeout = 0;
SET transaction_timeout = 0;
SET client_encoding = 'UTF8';
SET standard_conforming_strings = on;
SELECT pg_catalog.set_config('search_path', '', false);
SET check_function_bodies = false;
SET xmloption = content;
SET client_min_messages = warning;
SET row_security = off;

SET default_tablespace = '';

SET default_table_access_method = heap;

--
-- Name: account; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.account (
    account_id bigint NOT NULL,
    customer_id bigint NOT NULL,
    account_number character varying(20) NOT NULL,
    account_type character varying(20) NOT NULL,
    balance numeric(19,2) DEFAULT 0.00 NOT NULL,
    currency character varying(3) DEFAULT 'INR'::character varying NOT NULL,
    status character varying(10) DEFAULT 'ACTIVE'::character varying NOT NULL,
    created_at timestamp without time zone DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT account_account_type_check CHECK (((account_type)::text = ANY ((ARRAY['SAVINGS'::character varying, 'CURRENT'::character varying])::text[]))),
    CONSTRAINT account_balance_check CHECK ((balance >= (0)::numeric)),
    CONSTRAINT account_status_check CHECK (((status)::text = ANY ((ARRAY['ACTIVE'::character varying, 'FROZEN'::character varying, 'CLOSED'::character varying])::text[])))
);


--
-- Name: account_account_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.account ALTER COLUMN account_id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.account_account_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: account_application; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.account_application (
    application_id bigint NOT NULL,
    customer_id bigint NOT NULL,
    account_type character varying(20) NOT NULL,
    status character varying(20) DEFAULT 'PENDING'::character varying NOT NULL,
    reviewed_by bigint,
    rejection_reason text,
    submitted_at timestamp without time zone DEFAULT CURRENT_TIMESTAMP,
    reviewed_at timestamp without time zone,
    CONSTRAINT account_application_account_type_check CHECK (((account_type)::text = ANY ((ARRAY['SAVINGS'::character varying, 'CURRENT'::character varying])::text[]))),
    CONSTRAINT account_application_status_check CHECK (((status)::text = ANY ((ARRAY['PENDING'::character varying, 'UNDER_REVIEW'::character varying, 'APPROVED'::character varying, 'REJECTED'::character varying])::text[]))),
    CONSTRAINT valid_rejection_reason CHECK ((((status)::text <> 'REJECTED'::text) OR (rejection_reason IS NOT NULL)))
);


--
-- Name: account_application_application_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.account_application ALTER COLUMN application_id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.account_application_application_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: app_user; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.app_user (
    user_id bigint NOT NULL,
    username character varying(50) NOT NULL,
    email character varying(100) NOT NULL,
    password_hash character varying(255),
    role character varying(10) NOT NULL,
    is_active boolean DEFAULT true,
    created_at timestamp without time zone DEFAULT CURRENT_TIMESTAMP,
    must_change_password boolean DEFAULT false NOT NULL,
    temporary_password_expires_at timestamp without time zone,
    temporary_password_used boolean DEFAULT false NOT NULL,
    transaction_pin_hash character varying(255),
    CONSTRAINT app_user_role_check CHECK (((role)::text = ANY ((ARRAY['ADMIN'::character varying, 'USER'::character varying])::text[])))
);


--
-- Name: app_user_user_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.app_user ALTER COLUMN user_id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.app_user_user_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: bank_transaction; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.bank_transaction (
    transaction_id bigint NOT NULL,
    idempotency_key character varying(100) NOT NULL,
    from_account_id bigint,
    to_account_id bigint,
    transaction_type character varying(15) NOT NULL,
    amount numeric(19,2) NOT NULL,
    status character varying(10) DEFAULT 'PENDING'::character varying NOT NULL,
    description text,
    created_at timestamp without time zone DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT bank_transaction_amount_check CHECK ((amount > (0)::numeric)),
    CONSTRAINT bank_transaction_status_check CHECK (((status)::text = ANY ((ARRAY['PENDING'::character varying, 'SUCCESS'::character varying, 'FAILED'::character varying, 'REJECTED'::character varying])::text[]))),
    CONSTRAINT bank_transaction_transaction_type_check CHECK (((transaction_type)::text = ANY ((ARRAY['DEPOSIT'::character varying, 'WITHDRAWAL'::character varying, 'TRANSFER'::character varying])::text[]))),
    CONSTRAINT valid_transaction_accounts CHECK (((((transaction_type)::text = 'DEPOSIT'::text) AND (from_account_id IS NULL) AND (to_account_id IS NOT NULL)) OR (((transaction_type)::text = 'WITHDRAWAL'::text) AND (from_account_id IS NOT NULL) AND (to_account_id IS NULL)) OR (((transaction_type)::text = 'TRANSFER'::text) AND (from_account_id IS NOT NULL) AND (to_account_id IS NOT NULL) AND (from_account_id <> to_account_id))))
);


--
-- Name: bank_transaction_transaction_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.bank_transaction ALTER COLUMN transaction_id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.bank_transaction_transaction_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: customer; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.customer (
    customer_id bigint NOT NULL,
    user_id bigint,
    full_name character varying(100) NOT NULL,
    phone character varying(15),
    address text,
    created_at timestamp without time zone DEFAULT CURRENT_TIMESTAMP
);


--
-- Name: customer_customer_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.customer ALTER COLUMN customer_id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.customer_customer_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: customer_kyc; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.customer_kyc (
    kyc_id bigint NOT NULL,
    customer_id bigint NOT NULL,
    date_of_birth date NOT NULL,
    occupation character varying(100) NOT NULL,
    city character varying(100) NOT NULL,
    state character varying(100) NOT NULL,
    pin_code character varying(10) NOT NULL,
    document_type character varying(30) NOT NULL,
    document_number character varying(50) NOT NULL,
    identity_document_path text NOT NULL,
    address_document_path text NOT NULL,
    kyc_status character varying(20) DEFAULT 'PENDING'::character varying NOT NULL,
    admin_remarks text,
    verified_by bigint,
    submitted_at timestamp without time zone DEFAULT CURRENT_TIMESTAMP,
    verified_at timestamp without time zone,
    CONSTRAINT chk_kyc_document_type CHECK (((document_type)::text = ANY ((ARRAY['PAN_CARD'::character varying, 'PASSPORT'::character varying, 'VOTER_ID'::character varying, 'DRIVING_LICENSE'::character varying])::text[]))),
    CONSTRAINT chk_kyc_status CHECK (((kyc_status)::text = ANY ((ARRAY['PENDING'::character varying, 'VERIFIED'::character varying, 'REJECTED'::character varying])::text[])))
);


--
-- Name: customer_kyc_kyc_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.customer_kyc_kyc_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: customer_kyc_kyc_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.customer_kyc_kyc_id_seq OWNED BY public.customer_kyc.kyc_id;


--
-- Name: failed_transaction; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.failed_transaction (
    failure_id bigint NOT NULL,
    transaction_id bigint NOT NULL,
    failure_reason text NOT NULL,
    failed_at timestamp without time zone DEFAULT CURRENT_TIMESTAMP
);


--
-- Name: failed_transaction_failure_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.failed_transaction ALTER COLUMN failure_id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.failed_transaction_failure_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: kyc_submission_access; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.kyc_submission_access (
    access_id bigint NOT NULL,
    customer_id bigint NOT NULL,
    token_hash character varying(64) NOT NULL,
    expires_at timestamp without time zone NOT NULL,
    used_at timestamp without time zone,
    created_at timestamp without time zone DEFAULT CURRENT_TIMESTAMP,
    account_type character varying(20)
);


--
-- Name: kyc_submission_access_access_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.kyc_submission_access_access_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: kyc_submission_access_access_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.kyc_submission_access_access_id_seq OWNED BY public.kyc_submission_access.access_id;


--
-- Name: password_setup_token; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.password_setup_token (
    token_id bigint NOT NULL,
    user_id bigint NOT NULL,
    token_hash character varying(255) NOT NULL,
    expires_at timestamp without time zone NOT NULL,
    attempts integer DEFAULT 0 NOT NULL,
    created_at timestamp without time zone DEFAULT CURRENT_TIMESTAMP NOT NULL
);


--
-- Name: password_setup_token_token_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.password_setup_token ALTER COLUMN token_id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.password_setup_token_token_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: registration_verification; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.registration_verification (
    verification_id bigint NOT NULL,
    username character varying(30) NOT NULL,
    email character varying(255) NOT NULL,
    full_name character varying(100) NOT NULL,
    phone character varying(20) NOT NULL,
    address text NOT NULL,
    account_type character varying(20) NOT NULL,
    otp_hash character varying(255) NOT NULL,
    expires_at timestamp without time zone NOT NULL,
    attempts integer DEFAULT 0 NOT NULL,
    created_at timestamp without time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT registration_verification_account_type_check CHECK (((account_type)::text = ANY ((ARRAY['SAVINGS'::character varying, 'CURRENT'::character varying])::text[])))
);


--
-- Name: registration_verification_verification_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.registration_verification ALTER COLUMN verification_id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.registration_verification_verification_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: transaction_audit; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.transaction_audit (
    audit_id bigint NOT NULL,
    transaction_id bigint,
    actor_user_id bigint,
    action character varying(50) NOT NULL,
    details text,
    created_at timestamp without time zone DEFAULT CURRENT_TIMESTAMP
);


--
-- Name: transaction_audit_audit_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.transaction_audit ALTER COLUMN audit_id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.transaction_audit_audit_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: customer_kyc kyc_id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.customer_kyc ALTER COLUMN kyc_id SET DEFAULT nextval('public.customer_kyc_kyc_id_seq'::regclass);


--
-- Name: kyc_submission_access access_id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.kyc_submission_access ALTER COLUMN access_id SET DEFAULT nextval('public.kyc_submission_access_access_id_seq'::regclass);


--
-- Name: account account_account_number_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.account
    ADD CONSTRAINT account_account_number_key UNIQUE (account_number);


--
-- Name: account_application account_application_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.account_application
    ADD CONSTRAINT account_application_pkey PRIMARY KEY (application_id);


--
-- Name: account account_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.account
    ADD CONSTRAINT account_pkey PRIMARY KEY (account_id);


--
-- Name: app_user app_user_email_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.app_user
    ADD CONSTRAINT app_user_email_key UNIQUE (email);


--
-- Name: app_user app_user_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.app_user
    ADD CONSTRAINT app_user_pkey PRIMARY KEY (user_id);


--
-- Name: app_user app_user_username_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.app_user
    ADD CONSTRAINT app_user_username_key UNIQUE (username);


--
-- Name: bank_transaction bank_transaction_idempotency_key_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.bank_transaction
    ADD CONSTRAINT bank_transaction_idempotency_key_key UNIQUE (idempotency_key);


--
-- Name: bank_transaction bank_transaction_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.bank_transaction
    ADD CONSTRAINT bank_transaction_pkey PRIMARY KEY (transaction_id);


--
-- Name: customer_kyc customer_kyc_customer_id_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.customer_kyc
    ADD CONSTRAINT customer_kyc_customer_id_key UNIQUE (customer_id);


--
-- Name: customer_kyc customer_kyc_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.customer_kyc
    ADD CONSTRAINT customer_kyc_pkey PRIMARY KEY (kyc_id);


--
-- Name: customer customer_phone_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.customer
    ADD CONSTRAINT customer_phone_key UNIQUE (phone);


--
-- Name: customer customer_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.customer
    ADD CONSTRAINT customer_pkey PRIMARY KEY (customer_id);


--
-- Name: customer customer_user_id_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.customer
    ADD CONSTRAINT customer_user_id_key UNIQUE (user_id);


--
-- Name: failed_transaction failed_transaction_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.failed_transaction
    ADD CONSTRAINT failed_transaction_pkey PRIMARY KEY (failure_id);


--
-- Name: failed_transaction failed_transaction_transaction_id_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.failed_transaction
    ADD CONSTRAINT failed_transaction_transaction_id_key UNIQUE (transaction_id);


--
-- Name: kyc_submission_access kyc_submission_access_customer_id_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.kyc_submission_access
    ADD CONSTRAINT kyc_submission_access_customer_id_key UNIQUE (customer_id);


--
-- Name: kyc_submission_access kyc_submission_access_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.kyc_submission_access
    ADD CONSTRAINT kyc_submission_access_pkey PRIMARY KEY (access_id);


--
-- Name: password_setup_token password_setup_token_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.password_setup_token
    ADD CONSTRAINT password_setup_token_pkey PRIMARY KEY (token_id);


--
-- Name: registration_verification registration_verification_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.registration_verification
    ADD CONSTRAINT registration_verification_pkey PRIMARY KEY (verification_id);


--
-- Name: transaction_audit transaction_audit_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.transaction_audit
    ADD CONSTRAINT transaction_audit_pkey PRIMARY KEY (audit_id);


--
-- Name: password_setup_token unique_password_setup_user; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.password_setup_token
    ADD CONSTRAINT unique_password_setup_user UNIQUE (user_id);


--
-- Name: registration_verification unique_pending_registration_email; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.registration_verification
    ADD CONSTRAINT unique_pending_registration_email UNIQUE (email);


--
-- Name: registration_verification unique_pending_registration_username; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.registration_verification
    ADD CONSTRAINT unique_pending_registration_username UNIQUE (username);


--
-- Name: idx_account_customer; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_account_customer ON public.account USING btree (customer_id);


--
-- Name: idx_application_customer; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_application_customer ON public.account_application USING btree (customer_id);


--
-- Name: idx_application_status; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_application_status ON public.account_application USING btree (status);


--
-- Name: idx_audit_transaction; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_audit_transaction ON public.transaction_audit USING btree (transaction_id);


--
-- Name: idx_customer_user; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_customer_user ON public.customer USING btree (user_id);


--
-- Name: idx_transaction_created; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_transaction_created ON public.bank_transaction USING btree (created_at);


--
-- Name: idx_transaction_from; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_transaction_from ON public.bank_transaction USING btree (from_account_id);


--
-- Name: idx_transaction_status; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_transaction_status ON public.bank_transaction USING btree (status);


--
-- Name: idx_transaction_to; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_transaction_to ON public.bank_transaction USING btree (to_account_id);


--
-- Name: idx_unique_pending_application; Type: INDEX; Schema: public; Owner: -
--

CREATE UNIQUE INDEX idx_unique_pending_application ON public.account_application USING btree (customer_id, account_type) WHERE ((status)::text = ANY ((ARRAY['PENDING'::character varying, 'UNDER_REVIEW'::character varying])::text[]));


--
-- Name: account_application account_application_customer_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.account_application
    ADD CONSTRAINT account_application_customer_id_fkey FOREIGN KEY (customer_id) REFERENCES public.customer(customer_id);


--
-- Name: account_application account_application_reviewed_by_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.account_application
    ADD CONSTRAINT account_application_reviewed_by_fkey FOREIGN KEY (reviewed_by) REFERENCES public.app_user(user_id);


--
-- Name: account account_customer_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.account
    ADD CONSTRAINT account_customer_id_fkey FOREIGN KEY (customer_id) REFERENCES public.customer(customer_id);


--
-- Name: bank_transaction bank_transaction_from_account_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.bank_transaction
    ADD CONSTRAINT bank_transaction_from_account_id_fkey FOREIGN KEY (from_account_id) REFERENCES public.account(account_id);


--
-- Name: bank_transaction bank_transaction_to_account_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.bank_transaction
    ADD CONSTRAINT bank_transaction_to_account_id_fkey FOREIGN KEY (to_account_id) REFERENCES public.account(account_id);


--
-- Name: customer customer_user_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.customer
    ADD CONSTRAINT customer_user_id_fkey FOREIGN KEY (user_id) REFERENCES public.app_user(user_id);


--
-- Name: failed_transaction failed_transaction_transaction_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.failed_transaction
    ADD CONSTRAINT failed_transaction_transaction_id_fkey FOREIGN KEY (transaction_id) REFERENCES public.bank_transaction(transaction_id);


--
-- Name: customer_kyc fk_customer_kyc_customer; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.customer_kyc
    ADD CONSTRAINT fk_customer_kyc_customer FOREIGN KEY (customer_id) REFERENCES public.customer(customer_id);


--
-- Name: kyc_submission_access fk_kyc_access_customer; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.kyc_submission_access
    ADD CONSTRAINT fk_kyc_access_customer FOREIGN KEY (customer_id) REFERENCES public.customer(customer_id);


--
-- Name: password_setup_token password_setup_token_user_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.password_setup_token
    ADD CONSTRAINT password_setup_token_user_id_fkey FOREIGN KEY (user_id) REFERENCES public.app_user(user_id);


--
-- Name: transaction_audit transaction_audit_actor_user_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.transaction_audit
    ADD CONSTRAINT transaction_audit_actor_user_id_fkey FOREIGN KEY (actor_user_id) REFERENCES public.app_user(user_id);


--
-- Name: transaction_audit transaction_audit_transaction_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.transaction_audit
    ADD CONSTRAINT transaction_audit_transaction_id_fkey FOREIGN KEY (transaction_id) REFERENCES public.bank_transaction(transaction_id);


--
-- PostgreSQL database dump complete
--

\unrestrict XRIbzkfDiv4wVHTtZ8AJz6fKC4lfhajkTl6VKwNuzOUcEhf0fxBsyPrQYAPOhRU

