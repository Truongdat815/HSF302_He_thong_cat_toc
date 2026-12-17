-- Full local PostgreSQL dump (schema + data) for 4M1W Barbershop
-- Compatible with psql, pgAdmin, DBeaver, IntelliJ Database (PostgreSQL 14-18)
CREATE EXTENSION IF NOT EXISTS btree_gist;

--
-- PostgreSQL database dump
--


-- Dumped from database version 18.4
-- Dumped by pg_dump version 18.4

SET statement_timeout = 0;
SET lock_timeout = 0;
SET idle_in_transaction_session_timeout = 0;
SET client_encoding = 'UTF8';
SET standard_conforming_strings = on;
SELECT pg_catalog.set_config('search_path', '', false);
SET check_function_bodies = false;
SET xmloption = content;
SET client_min_messages = warning;
SET row_security = off;

ALTER TABLE IF EXISTS ONLY barbershop.service_stage_barber DROP CONSTRAINT IF EXISTS service_stage_barber_service_stage_id_fkey;
ALTER TABLE IF EXISTS ONLY barbershop.service_stage_barber DROP CONSTRAINT IF EXISTS service_stage_barber_barber_id_fkey;
ALTER TABLE IF EXISTS ONLY barbershop.service_combo_item DROP CONSTRAINT IF EXISTS service_combo_item_combo_service_id_fkey;
ALTER TABLE IF EXISTS ONLY barbershop.service_combo_item DROP CONSTRAINT IF EXISTS service_combo_item_child_service_id_fkey;
ALTER TABLE IF EXISTS ONLY barbershop.notification DROP CONSTRAINT IF EXISTS fk_r45;
ALTER TABLE IF EXISTS ONLY barbershop.article_service DROP CONSTRAINT IF EXISTS fk_r44;
ALTER TABLE IF EXISTS ONLY barbershop.article_service DROP CONSTRAINT IF EXISTS fk_r43;
ALTER TABLE IF EXISTS ONLY barbershop.article DROP CONSTRAINT IF EXISTS fk_r42;
ALTER TABLE IF EXISTS ONLY barbershop.review DROP CONSTRAINT IF EXISTS fk_r41;
ALTER TABLE IF EXISTS ONLY barbershop.payment_allocation DROP CONSTRAINT IF EXISTS fk_r40;
ALTER TABLE IF EXISTS ONLY barbershop.payment_allocation DROP CONSTRAINT IF EXISTS fk_r39;
ALTER TABLE IF EXISTS ONLY barbershop.payment DROP CONSTRAINT IF EXISTS fk_r38;
ALTER TABLE IF EXISTS ONLY barbershop.payment DROP CONSTRAINT IF EXISTS fk_r37;
ALTER TABLE IF EXISTS ONLY barbershop.appointment_detail DROP CONSTRAINT IF EXISTS fk_r36;
ALTER TABLE IF EXISTS ONLY barbershop.appointment_detail DROP CONSTRAINT IF EXISTS fk_r35;
ALTER TABLE IF EXISTS ONLY barbershop.appointment_schedule DROP CONSTRAINT IF EXISTS fk_r34;
ALTER TABLE IF EXISTS ONLY barbershop.appointment_schedule DROP CONSTRAINT IF EXISTS fk_r33;
ALTER TABLE IF EXISTS ONLY barbershop.appointment_service DROP CONSTRAINT IF EXISTS fk_r32;
ALTER TABLE IF EXISTS ONLY barbershop.appointment_service DROP CONSTRAINT IF EXISTS fk_r31;
ALTER TABLE IF EXISTS ONLY barbershop.appointment_service DROP CONSTRAINT IF EXISTS fk_r30;
ALTER TABLE IF EXISTS ONLY barbershop.appointment DROP CONSTRAINT IF EXISTS fk_r29;
ALTER TABLE IF EXISTS ONLY barbershop.appointment DROP CONSTRAINT IF EXISTS fk_r28;
ALTER TABLE IF EXISTS ONLY barbershop.barber_portfolio DROP CONSTRAINT IF EXISTS fk_r27;
ALTER TABLE IF EXISTS ONLY barbershop.certification DROP CONSTRAINT IF EXISTS fk_r26;
ALTER TABLE IF EXISTS ONLY barbershop.service_level_price DROP CONSTRAINT IF EXISTS fk_r25;
ALTER TABLE IF EXISTS ONLY barbershop.service_level_price DROP CONSTRAINT IF EXISTS fk_r24;
ALTER TABLE IF EXISTS ONLY barbershop.barber_service DROP CONSTRAINT IF EXISTS fk_r23;
ALTER TABLE IF EXISTS ONLY barbershop.barber_service DROP CONSTRAINT IF EXISTS fk_r22;
ALTER TABLE IF EXISTS ONLY barbershop.barber_specialty DROP CONSTRAINT IF EXISTS fk_r21;
ALTER TABLE IF EXISTS ONLY barbershop.barber_specialty DROP CONSTRAINT IF EXISTS fk_r20;
ALTER TABLE IF EXISTS ONLY barbershop.service_stage DROP CONSTRAINT IF EXISTS fk_r19;
ALTER TABLE IF EXISTS ONLY barbershop.service DROP CONSTRAINT IF EXISTS fk_r18;
ALTER TABLE IF EXISTS ONLY barbershop.service DROP CONSTRAINT IF EXISTS fk_r17;
ALTER TABLE IF EXISTS ONLY barbershop.barber_schedule DROP CONSTRAINT IF EXISTS fk_r16;
ALTER TABLE IF EXISTS ONLY barbershop.barber_schedule DROP CONSTRAINT IF EXISTS fk_r15;
ALTER TABLE IF EXISTS ONLY barbershop.barber_schedule DROP CONSTRAINT IF EXISTS fk_r14;
ALTER TABLE IF EXISTS ONLY barbershop.barber_schedule DROP CONSTRAINT IF EXISTS fk_r13;
ALTER TABLE IF EXISTS ONLY barbershop.barber_leave DROP CONSTRAINT IF EXISTS fk_r12;
ALTER TABLE IF EXISTS ONLY barbershop.barber_leave DROP CONSTRAINT IF EXISTS fk_r11;
ALTER TABLE IF EXISTS ONLY barbershop.schedule_template DROP CONSTRAINT IF EXISTS fk_r10;
ALTER TABLE IF EXISTS ONLY barbershop.barber DROP CONSTRAINT IF EXISTS fk_r09;
ALTER TABLE IF EXISTS ONLY barbershop.barber DROP CONSTRAINT IF EXISTS fk_r08;
ALTER TABLE IF EXISTS ONLY barbershop.barber DROP CONSTRAINT IF EXISTS fk_r07;
ALTER TABLE IF EXISTS ONLY barbershop.branch_schedule DROP CONSTRAINT IF EXISTS fk_r06;
ALTER TABLE IF EXISTS ONLY barbershop.password_reset_token DROP CONSTRAINT IF EXISTS fk_r05;
ALTER TABLE IF EXISTS ONLY barbershop.admin DROP CONSTRAINT IF EXISTS fk_r04;
ALTER TABLE IF EXISTS ONLY barbershop.customer DROP CONSTRAINT IF EXISTS fk_r03;
ALTER TABLE IF EXISTS ONLY barbershop.customer DROP CONSTRAINT IF EXISTS fk_r02;
ALTER TABLE IF EXISTS ONLY barbershop.customer DROP CONSTRAINT IF EXISTS fk_r01;
ALTER TABLE IF EXISTS ONLY barbershop.branch_opening_hour DROP CONSTRAINT IF EXISTS branch_opening_hour_branch_id_fkey;
ALTER TABLE IF EXISTS ONLY barbershop.branch_daily_roster DROP CONSTRAINT IF EXISTS branch_daily_roster_second_barber_id_fkey;
ALTER TABLE IF EXISTS ONLY barbershop.branch_daily_roster DROP CONSTRAINT IF EXISTS branch_daily_roster_first_barber_id_fkey;
ALTER TABLE IF EXISTS ONLY barbershop.branch_daily_roster DROP CONSTRAINT IF EXISTS branch_daily_roster_branch_id_fkey;
ALTER TABLE IF EXISTS ONLY barbershop.booking_hold DROP CONSTRAINT IF EXISTS booking_hold_appointment_id_fkey;
ALTER TABLE IF EXISTS ONLY barbershop.barber_pay_rate DROP CONSTRAINT IF EXISTS barber_pay_rate_service_stage_id_fkey;
ALTER TABLE IF EXISTS ONLY barbershop.barber_pay_rate DROP CONSTRAINT IF EXISTS barber_pay_rate_barber_id_fkey;
ALTER TABLE IF EXISTS ONLY barbershop.barber_commission_payout DROP CONSTRAINT IF EXISTS barber_commission_payout_barber_commission_id_fkey;
ALTER TABLE IF EXISTS ONLY barbershop.barber_commission_payout DROP CONSTRAINT IF EXISTS barber_commission_payout_admin_id_fkey;
ALTER TABLE IF EXISTS ONLY barbershop.barber_commission DROP CONSTRAINT IF EXISTS barber_commission_barber_id_fkey;
ALTER TABLE IF EXISTS ONLY barbershop.barber_commission DROP CONSTRAINT IF EXISTS barber_commission_appointment_service_id_fkey;
ALTER TABLE IF EXISTS ONLY barbershop.barber_commission DROP CONSTRAINT IF EXISTS barber_commission_appointment_detail_id_fkey;
ALTER TABLE IF EXISTS ONLY barbershop.appointment_change_proposal DROP CONSTRAINT IF EXISTS appointment_change_proposal_proposed_barber_id_fkey;
ALTER TABLE IF EXISTS ONLY barbershop.appointment_change_proposal DROP CONSTRAINT IF EXISTS appointment_change_proposal_original_barber_id_fkey;
ALTER TABLE IF EXISTS ONLY barbershop.appointment_change_proposal DROP CONSTRAINT IF EXISTS appointment_change_proposal_appointment_detail_id_fkey;
DROP TRIGGER IF EXISTS trg_updated_at ON barbershop.specialty;
DROP TRIGGER IF EXISTS trg_updated_at ON barbershop.service_stage;
DROP TRIGGER IF EXISTS trg_updated_at ON barbershop.service_level_price;
DROP TRIGGER IF EXISTS trg_updated_at ON barbershop.service_category;
DROP TRIGGER IF EXISTS trg_updated_at ON barbershop.service;
DROP TRIGGER IF EXISTS trg_updated_at ON barbershop.schedule_template;
DROP TRIGGER IF EXISTS trg_updated_at ON barbershop.review;
DROP TRIGGER IF EXISTS trg_updated_at ON barbershop.payment;
DROP TRIGGER IF EXISTS trg_updated_at ON barbershop.password_reset_token;
DROP TRIGGER IF EXISTS trg_updated_at ON barbershop.notification;
DROP TRIGGER IF EXISTS trg_updated_at ON barbershop.customer_tier;
DROP TRIGGER IF EXISTS trg_updated_at ON barbershop.customer;
DROP TRIGGER IF EXISTS trg_updated_at ON barbershop.certification;
DROP TRIGGER IF EXISTS trg_updated_at ON barbershop.branch_schedule;
DROP TRIGGER IF EXISTS trg_updated_at ON barbershop.branch;
DROP TRIGGER IF EXISTS trg_updated_at ON barbershop.barber_schedule;
DROP TRIGGER IF EXISTS trg_updated_at ON barbershop.barber_portfolio;
DROP TRIGGER IF EXISTS trg_updated_at ON barbershop.barber_level;
DROP TRIGGER IF EXISTS trg_updated_at ON barbershop.barber_leave;
DROP TRIGGER IF EXISTS trg_updated_at ON barbershop.barber;
DROP TRIGGER IF EXISTS trg_updated_at ON barbershop.badge_rule;
DROP TRIGGER IF EXISTS trg_updated_at ON barbershop.article;
DROP TRIGGER IF EXISTS trg_updated_at ON barbershop.appointment_service;
DROP TRIGGER IF EXISTS trg_updated_at ON barbershop.appointment_schedule;
DROP TRIGGER IF EXISTS trg_updated_at ON barbershop.appointment_detail;
DROP TRIGGER IF EXISTS trg_updated_at ON barbershop.appointment;
DROP TRIGGER IF EXISTS trg_updated_at ON barbershop.admin;
DROP TRIGGER IF EXISTS trg_updated_at ON barbershop.account;
DROP INDEX IF EXISTS barbershop.ix_schedule_start_status;
DROP INDEX IF EXISTS barbershop.ix_review_status_date;
DROP INDEX IF EXISTS barbershop.ix_r45;
DROP INDEX IF EXISTS barbershop.ix_r44;
DROP INDEX IF EXISTS barbershop.ix_r42;
DROP INDEX IF EXISTS barbershop.ix_r40;
DROP INDEX IF EXISTS barbershop.ix_r38;
DROP INDEX IF EXISTS barbershop.ix_r37;
DROP INDEX IF EXISTS barbershop.ix_r36;
DROP INDEX IF EXISTS barbershop.ix_r35;
DROP INDEX IF EXISTS barbershop.ix_r34;
DROP INDEX IF EXISTS barbershop.ix_r32;
DROP INDEX IF EXISTS barbershop.ix_r31;
DROP INDEX IF EXISTS barbershop.ix_r29;
DROP INDEX IF EXISTS barbershop.ix_r28;
DROP INDEX IF EXISTS barbershop.ix_r27;
DROP INDEX IF EXISTS barbershop.ix_r26;
DROP INDEX IF EXISTS barbershop.ix_r25;
DROP INDEX IF EXISTS barbershop.ix_r23;
DROP INDEX IF EXISTS barbershop.ix_r21;
DROP INDEX IF EXISTS barbershop.ix_r18;
DROP INDEX IF EXISTS barbershop.ix_r17;
DROP INDEX IF EXISTS barbershop.ix_r13;
DROP INDEX IF EXISTS barbershop.ix_r12;
DROP INDEX IF EXISTS barbershop.ix_r11;
DROP INDEX IF EXISTS barbershop.ix_r10;
DROP INDEX IF EXISTS barbershop.ix_r09;
DROP INDEX IF EXISTS barbershop.ix_r08;
DROP INDEX IF EXISTS barbershop.ix_r06;
DROP INDEX IF EXISTS barbershop.ix_r05;
DROP INDEX IF EXISTS barbershop.ix_r03;
DROP INDEX IF EXISTS barbershop.ix_r02;
DROP INDEX IF EXISTS barbershop.ix_payment_status_date;
DROP INDEX IF EXISTS barbershop.ix_notification_queue;
DROP INDEX IF EXISTS barbershop.ix_branch_schedule_availability;
DROP INDEX IF EXISTS barbershop.ix_barber_schedule_availability;
DROP INDEX IF EXISTS barbershop.ix_appointment_customer_date;
DROP INDEX IF EXISTS barbershop.ix_appointment_branch_status;
DROP INDEX IF EXISTS barbershop.idx_service_combo_item_child;
DROP INDEX IF EXISTS barbershop.idx_branch_opening_hour_effective;
DROP INDEX IF EXISTS barbershop.idx_booking_hold_expiry;
DROP INDEX IF EXISTS barbershop.idx_barber_schedule_window;
DROP INDEX IF EXISTS barbershop.idx_barber_commission_payout_credit;
DROP INDEX IF EXISTS barbershop.idx_barber_commission_month;
DROP INDEX IF EXISTS barbershop.idx_appointment_change_detail;
ALTER TABLE IF EXISTS ONLY barbershop.branch_daily_roster DROP CONSTRAINT IF EXISTS uq_branch_daily_roster;
ALTER TABLE IF EXISTS ONLY barbershop.barber_pay_rate DROP CONSTRAINT IF EXISTS uq_barber_pay_rate_start;
ALTER TABLE IF EXISTS ONLY barbershop.specialty DROP CONSTRAINT IF EXISTS specialty_pkey;
ALTER TABLE IF EXISTS ONLY barbershop.specialty DROP CONSTRAINT IF EXISTS specialty_name_key;
ALTER TABLE IF EXISTS ONLY barbershop.service_stage DROP CONSTRAINT IF EXISTS service_stage_service_id_sequence_order_key;
ALTER TABLE IF EXISTS ONLY barbershop.service_stage DROP CONSTRAINT IF EXISTS service_stage_pkey;
ALTER TABLE IF EXISTS ONLY barbershop.service_stage_barber DROP CONSTRAINT IF EXISTS service_stage_barber_pkey;
ALTER TABLE IF EXISTS ONLY barbershop.service DROP CONSTRAINT IF EXISTS service_pkey;
ALTER TABLE IF EXISTS ONLY barbershop.service_level_price DROP CONSTRAINT IF EXISTS service_level_price_service_id_barber_level_id_key;
ALTER TABLE IF EXISTS ONLY barbershop.service_level_price DROP CONSTRAINT IF EXISTS service_level_price_pkey;
ALTER TABLE IF EXISTS ONLY barbershop.service_combo_item DROP CONSTRAINT IF EXISTS service_combo_item_pkey;
ALTER TABLE IF EXISTS ONLY barbershop.service_combo_item DROP CONSTRAINT IF EXISTS service_combo_item_combo_service_id_child_service_id_key;
ALTER TABLE IF EXISTS ONLY barbershop.service_category DROP CONSTRAINT IF EXISTS service_category_pkey;
ALTER TABLE IF EXISTS ONLY barbershop.service_category DROP CONSTRAINT IF EXISTS service_category_name_key;
ALTER TABLE IF EXISTS ONLY barbershop.schedule_template DROP CONSTRAINT IF EXISTS schedule_template_pkey;
ALTER TABLE IF EXISTS ONLY barbershop.review DROP CONSTRAINT IF EXISTS review_pkey;
ALTER TABLE IF EXISTS ONLY barbershop.review DROP CONSTRAINT IF EXISTS review_appointment_detail_id_key;
ALTER TABLE IF EXISTS ONLY barbershop.payment DROP CONSTRAINT IF EXISTS payment_transaction_reference_key;
ALTER TABLE IF EXISTS ONLY barbershop.payment DROP CONSTRAINT IF EXISTS payment_pkey;
ALTER TABLE IF EXISTS ONLY barbershop.payment DROP CONSTRAINT IF EXISTS payment_idempotency_key_key;
ALTER TABLE IF EXISTS ONLY barbershop.payment_allocation DROP CONSTRAINT IF EXISTS payment_allocation_pkey;
ALTER TABLE IF EXISTS ONLY barbershop.password_reset_token DROP CONSTRAINT IF EXISTS password_reset_token_token_hash_key;
ALTER TABLE IF EXISTS ONLY barbershop.password_reset_token DROP CONSTRAINT IF EXISTS password_reset_token_pkey;
ALTER TABLE IF EXISTS ONLY barbershop.notification DROP CONSTRAINT IF EXISTS notification_pkey;
ALTER TABLE IF EXISTS ONLY barbershop.notification DROP CONSTRAINT IF EXISTS notification_idempotency_key_key;
ALTER TABLE IF EXISTS ONLY barbershop.barber_leave DROP CONSTRAINT IF EXISTS leave_request_pkey;
ALTER TABLE IF EXISTS ONLY barbershop.customer_tier DROP CONSTRAINT IF EXISTS customer_tier_pkey;
ALTER TABLE IF EXISTS ONLY barbershop.customer_tier DROP CONSTRAINT IF EXISTS customer_tier_name_key;
ALTER TABLE IF EXISTS ONLY barbershop.customer DROP CONSTRAINT IF EXISTS customer_pkey;
ALTER TABLE IF EXISTS ONLY barbershop.certification DROP CONSTRAINT IF EXISTS certification_pkey;
ALTER TABLE IF EXISTS ONLY barbershop.branch_schedule DROP CONSTRAINT IF EXISTS branch_schedule_pkey;
ALTER TABLE IF EXISTS ONLY barbershop.branch DROP CONSTRAINT IF EXISTS branch_pkey;
ALTER TABLE IF EXISTS ONLY barbershop.branch_opening_hour DROP CONSTRAINT IF EXISTS branch_opening_hour_pkey;
ALTER TABLE IF EXISTS ONLY barbershop.branch_daily_roster DROP CONSTRAINT IF EXISTS branch_daily_roster_pkey;
ALTER TABLE IF EXISTS ONLY barbershop.barber_schedule DROP CONSTRAINT IF EXISTS booking_no_overlap;
ALTER TABLE IF EXISTS ONLY barbershop.booking_hold DROP CONSTRAINT IF EXISTS booking_hold_pkey;
ALTER TABLE IF EXISTS ONLY barbershop.booking_hold DROP CONSTRAINT IF EXISTS booking_hold_appointment_id_key;
ALTER TABLE IF EXISTS ONLY barbershop.barber_specialty DROP CONSTRAINT IF EXISTS barber_specialty_pkey;
ALTER TABLE IF EXISTS ONLY barbershop.barber_service DROP CONSTRAINT IF EXISTS barber_service_pkey;
ALTER TABLE IF EXISTS ONLY barbershop.barber_schedule DROP CONSTRAINT IF EXISTS barber_schedule_schedule_template_id_starts_at_key;
ALTER TABLE IF EXISTS ONLY barbershop.barber_schedule DROP CONSTRAINT IF EXISTS barber_schedule_pkey;
ALTER TABLE IF EXISTS ONLY barbershop.barber_schedule DROP CONSTRAINT IF EXISTS barber_schedule_leave_request_id_key;
ALTER TABLE IF EXISTS ONLY barbershop.barber_schedule DROP CONSTRAINT IF EXISTS barber_schedule_appointment_detail_id_key;
ALTER TABLE IF EXISTS ONLY barbershop.barber_portfolio DROP CONSTRAINT IF EXISTS barber_portfolio_pkey;
ALTER TABLE IF EXISTS ONLY barbershop.barber DROP CONSTRAINT IF EXISTS barber_pkey;
ALTER TABLE IF EXISTS ONLY barbershop.barber_pay_rate DROP CONSTRAINT IF EXISTS barber_pay_rate_pkey;
ALTER TABLE IF EXISTS ONLY barbershop.barber_level DROP CONSTRAINT IF EXISTS barber_level_rank_order_key;
ALTER TABLE IF EXISTS ONLY barbershop.barber_level DROP CONSTRAINT IF EXISTS barber_level_pkey;
ALTER TABLE IF EXISTS ONLY barbershop.barber_level DROP CONSTRAINT IF EXISTS barber_level_name_key;
ALTER TABLE IF EXISTS ONLY barbershop.barber_commission DROP CONSTRAINT IF EXISTS barber_commission_pkey;
ALTER TABLE IF EXISTS ONLY barbershop.barber_commission_payout DROP CONSTRAINT IF EXISTS barber_commission_payout_pkey;
ALTER TABLE IF EXISTS ONLY barbershop.barber_commission DROP CONSTRAINT IF EXISTS barber_commission_appointment_detail_id_key;
ALTER TABLE IF EXISTS ONLY barbershop.badge_rule DROP CONSTRAINT IF EXISTS badge_rule_rank_order_key;
ALTER TABLE IF EXISTS ONLY barbershop.badge_rule DROP CONSTRAINT IF EXISTS badge_rule_pkey;
ALTER TABLE IF EXISTS ONLY barbershop.badge_rule DROP CONSTRAINT IF EXISTS badge_rule_name_key;
ALTER TABLE IF EXISTS ONLY barbershop.article DROP CONSTRAINT IF EXISTS article_slug_key;
ALTER TABLE IF EXISTS ONLY barbershop.article_service DROP CONSTRAINT IF EXISTS article_service_pkey;
ALTER TABLE IF EXISTS ONLY barbershop.article DROP CONSTRAINT IF EXISTS article_pkey;
ALTER TABLE IF EXISTS ONLY barbershop.appointment_service DROP CONSTRAINT IF EXISTS appointment_service_pkey;
ALTER TABLE IF EXISTS ONLY barbershop.appointment_service DROP CONSTRAINT IF EXISTS appointment_service_appointment_id_line_no_key;
ALTER TABLE IF EXISTS ONLY barbershop.appointment_schedule DROP CONSTRAINT IF EXISTS appointment_schedule_pkey;
ALTER TABLE IF EXISTS ONLY barbershop.appointment_schedule DROP CONSTRAINT IF EXISTS appointment_schedule_appointment_service_id_service_stage_i_key;
ALTER TABLE IF EXISTS ONLY barbershop.appointment DROP CONSTRAINT IF EXISTS appointment_pkey;
ALTER TABLE IF EXISTS ONLY barbershop.appointment_detail DROP CONSTRAINT IF EXISTS appointment_detail_pkey;
ALTER TABLE IF EXISTS ONLY barbershop.appointment_change_proposal DROP CONSTRAINT IF EXISTS appointment_change_proposal_pkey;
ALTER TABLE IF EXISTS ONLY barbershop.appointment DROP CONSTRAINT IF EXISTS appointment_appointment_code_key;
ALTER TABLE IF EXISTS ONLY barbershop.admin DROP CONSTRAINT IF EXISTS admin_pkey;
ALTER TABLE IF EXISTS ONLY barbershop.account DROP CONSTRAINT IF EXISTS account_pkey;
ALTER TABLE IF EXISTS ONLY barbershop.account DROP CONSTRAINT IF EXISTS account_phone_key;
DROP TABLE IF EXISTS barbershop.specialty;
DROP TABLE IF EXISTS barbershop.service_stage_barber;
DROP TABLE IF EXISTS barbershop.service_stage;
DROP TABLE IF EXISTS barbershop.service_level_price;
DROP TABLE IF EXISTS barbershop.service_combo_item;
DROP TABLE IF EXISTS barbershop.service_category;
DROP TABLE IF EXISTS barbershop.service;
DROP TABLE IF EXISTS barbershop.schedule_template;
DROP TABLE IF EXISTS barbershop.review;
DROP TABLE IF EXISTS barbershop.payment_allocation;
DROP TABLE IF EXISTS barbershop.payment;
DROP TABLE IF EXISTS barbershop.password_reset_token;
DROP TABLE IF EXISTS barbershop.notification;
DROP TABLE IF EXISTS barbershop.customer_tier;
DROP TABLE IF EXISTS barbershop.customer;
DROP TABLE IF EXISTS barbershop.certification;
DROP TABLE IF EXISTS barbershop.branch_schedule;
DROP TABLE IF EXISTS barbershop.branch_opening_hour;
DROP TABLE IF EXISTS barbershop.branch_daily_roster;
DROP TABLE IF EXISTS barbershop.branch;
DROP TABLE IF EXISTS barbershop.booking_hold;
DROP TABLE IF EXISTS barbershop.barber_specialty;
DROP TABLE IF EXISTS barbershop.barber_service;
DROP TABLE IF EXISTS barbershop.barber_schedule;
DROP TABLE IF EXISTS barbershop.barber_portfolio;
DROP TABLE IF EXISTS barbershop.barber_pay_rate;
DROP TABLE IF EXISTS barbershop.barber_level;
DROP TABLE IF EXISTS barbershop.barber_leave;
DROP TABLE IF EXISTS barbershop.barber_commission_payout;
DROP TABLE IF EXISTS barbershop.barber_commission;
DROP TABLE IF EXISTS barbershop.barber;
DROP TABLE IF EXISTS barbershop.badge_rule;
DROP TABLE IF EXISTS barbershop.article_service;
DROP TABLE IF EXISTS barbershop.article;
DROP TABLE IF EXISTS barbershop.appointment_service;
DROP TABLE IF EXISTS barbershop.appointment_schedule;
DROP TABLE IF EXISTS barbershop.appointment_detail;
DROP TABLE IF EXISTS barbershop.appointment_change_proposal;
DROP TABLE IF EXISTS barbershop.appointment;
DROP TABLE IF EXISTS barbershop.admin;
DROP TABLE IF EXISTS barbershop.account;
DROP FUNCTION IF EXISTS barbershop.set_updated_at();
DROP SCHEMA IF EXISTS barbershop;
--
-- Name: barbershop; Type: SCHEMA; Schema: -; Owner: -
--

CREATE SCHEMA barbershop;


--
-- Name: set_updated_at(); Type: FUNCTION; Schema: barbershop; Owner: -
--

CREATE FUNCTION barbershop.set_updated_at() RETURNS trigger
    LANGUAGE plpgsql
    SET search_path TO 'pg_catalog'
    AS $$ BEGIN NEW.updated_at := CURRENT_TIMESTAMP; RETURN NEW; END; $$;


SET default_tablespace = '';

SET default_table_access_method = heap;

--
-- Name: account; Type: TABLE; Schema: barbershop; Owner: -
--

CREATE TABLE barbershop.account (
    account_id bigint NOT NULL,
    phone character varying(20) NOT NULL,
    password_hash character varying(255) NOT NULL,
    full_name character varying(150) NOT NULL,
    email character varying(254),
    status character varying(20) DEFAULT 'ACTIVE'::character varying NOT NULL,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT account_status_check CHECK (((status)::text = ANY (ARRAY[('ACTIVE'::character varying)::text, ('DISABLED'::character varying)::text])))
);


--
-- Name: account_account_id_seq; Type: SEQUENCE; Schema: barbershop; Owner: -
--

ALTER TABLE barbershop.account ALTER COLUMN account_id ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME barbershop.account_account_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: admin; Type: TABLE; Schema: barbershop; Owner: -
--

CREATE TABLE barbershop.admin (
    admin_id bigint NOT NULL,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL
);


--
-- Name: appointment; Type: TABLE; Schema: barbershop; Owner: -
--

CREATE TABLE barbershop.appointment (
    appointment_id bigint NOT NULL,
    appointment_code character varying(40) NOT NULL,
    customer_id bigint NOT NULL,
    branch_id bigint NOT NULL,
    status character varying(20) DEFAULT 'PENDING'::character varying NOT NULL,
    contact_name character varying(150) NOT NULL,
    contact_phone character varying(20) NOT NULL,
    note text,
    cancel_notice_minutes integer NOT NULL,
    policy_accepted_at timestamp with time zone NOT NULL,
    cancelled_at timestamp with time zone,
    cancellation_reason text,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT appointment_cancel_notice_minutes_check CHECK ((cancel_notice_minutes >= 0)),
    CONSTRAINT appointment_status_check CHECK (((status)::text = ANY (ARRAY[('PENDING'::character varying)::text, ('CONFIRMED'::character varying)::text, ('IN_PROGRESS'::character varying)::text, ('COMPLETED'::character varying)::text, ('CANCELLED'::character varying)::text])))
);


--
-- Name: appointment_appointment_id_seq; Type: SEQUENCE; Schema: barbershop; Owner: -
--

ALTER TABLE barbershop.appointment ALTER COLUMN appointment_id ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME barbershop.appointment_appointment_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: appointment_change_proposal; Type: TABLE; Schema: barbershop; Owner: -
--

CREATE TABLE barbershop.appointment_change_proposal (
    appointment_change_proposal_id bigint CONSTRAINT appointment_change_proposal_appointment_change_proposa_not_null NOT NULL,
    appointment_detail_id bigint NOT NULL,
    original_barber_id bigint NOT NULL,
    proposed_barber_id bigint NOT NULL,
    original_start timestamp with time zone NOT NULL,
    proposed_start timestamp with time zone NOT NULL,
    note character varying(400),
    status character varying(20) NOT NULL,
    created_at timestamp with time zone NOT NULL,
    resolved_at timestamp with time zone,
    duty_substitution boolean DEFAULT false NOT NULL,
    CONSTRAINT ck_appointment_change_status CHECK (((status)::text = ANY (ARRAY[('PENDING'::character varying)::text, ('ACCEPTED'::character varying)::text, ('DECLINED'::character varying)::text, ('CANCELLED'::character varying)::text])))
);


--
-- Name: appointment_change_proposal_appointment_change_proposal_id_seq; Type: SEQUENCE; Schema: barbershop; Owner: -
--

ALTER TABLE barbershop.appointment_change_proposal ALTER COLUMN appointment_change_proposal_id ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME barbershop.appointment_change_proposal_appointment_change_proposal_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: appointment_detail; Type: TABLE; Schema: barbershop; Owner: -
--

CREATE TABLE barbershop.appointment_detail (
    appointment_detail_id bigint NOT NULL,
    appointment_schedule_id bigint NOT NULL,
    barber_id bigint NOT NULL,
    task_description text NOT NULL,
    starts_at timestamp with time zone NOT NULL,
    ends_at timestamp with time zone NOT NULL,
    status character varying(20) DEFAULT 'PENDING'::character varying NOT NULL,
    note text,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    barber_requested boolean,
    CONSTRAINT appointment_detail_check CHECK ((starts_at < ends_at)),
    CONSTRAINT appointment_detail_status_check CHECK (((status)::text = ANY (ARRAY[('PENDING'::character varying)::text, ('CONFIRMED'::character varying)::text, ('IN_PROGRESS'::character varying)::text, ('COMPLETED'::character varying)::text, ('CANCELLED'::character varying)::text, ('REJECTED'::character varying)::text])))
);


--
-- Name: appointment_detail_appointment_detail_id_seq; Type: SEQUENCE; Schema: barbershop; Owner: -
--

ALTER TABLE barbershop.appointment_detail ALTER COLUMN appointment_detail_id ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME barbershop.appointment_detail_appointment_detail_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: appointment_schedule; Type: TABLE; Schema: barbershop; Owner: -
--

CREATE TABLE barbershop.appointment_schedule (
    appointment_schedule_id bigint NOT NULL,
    appointment_service_id bigint NOT NULL,
    service_stage_id bigint NOT NULL,
    starts_at timestamp with time zone NOT NULL,
    ends_at timestamp with time zone NOT NULL,
    status character varying(20) DEFAULT 'PENDING'::character varying NOT NULL,
    note text,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    commission_base_amount numeric(14,2),
    CONSTRAINT appointment_schedule_check CHECK ((starts_at < ends_at)),
    CONSTRAINT appointment_schedule_status_check CHECK (((status)::text = ANY (ARRAY[('PENDING'::character varying)::text, ('CONFIRMED'::character varying)::text, ('IN_PROGRESS'::character varying)::text, ('COMPLETED'::character varying)::text, ('CANCELLED'::character varying)::text])))
);


--
-- Name: appointment_schedule_appointment_schedule_id_seq; Type: SEQUENCE; Schema: barbershop; Owner: -
--

ALTER TABLE barbershop.appointment_schedule ALTER COLUMN appointment_schedule_id ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME barbershop.appointment_schedule_appointment_schedule_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: appointment_service; Type: TABLE; Schema: barbershop; Owner: -
--

CREATE TABLE barbershop.appointment_service (
    appointment_service_id bigint NOT NULL,
    appointment_id bigint NOT NULL,
    service_id bigint NOT NULL,
    line_no integer NOT NULL,
    pricing_barber_id bigint NOT NULL,
    agreed_price numeric(14,2) NOT NULL,
    service_name_snapshot character varying(150) NOT NULL,
    status character varying(20) DEFAULT 'PENDING'::character varying NOT NULL,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT appointment_service_agreed_price_check CHECK ((agreed_price >= (0)::numeric)),
    CONSTRAINT appointment_service_line_no_check CHECK ((line_no > 0)),
    CONSTRAINT appointment_service_status_check CHECK (((status)::text = ANY (ARRAY[('PENDING'::character varying)::text, ('CONFIRMED'::character varying)::text, ('IN_PROGRESS'::character varying)::text, ('COMPLETED'::character varying)::text, ('CANCELLED'::character varying)::text])))
);


--
-- Name: appointment_service_appointment_service_id_seq; Type: SEQUENCE; Schema: barbershop; Owner: -
--

ALTER TABLE barbershop.appointment_service ALTER COLUMN appointment_service_id ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME barbershop.appointment_service_appointment_service_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: article; Type: TABLE; Schema: barbershop; Owner: -
--

CREATE TABLE barbershop.article (
    article_id bigint NOT NULL,
    admin_id bigint NOT NULL,
    title character varying(200) NOT NULL,
    slug character varying(220) NOT NULL,
    summary text,
    content text NOT NULL,
    cover_image_url character varying(2048),
    status character varying(20) DEFAULT 'DRAFT'::character varying NOT NULL,
    published_at timestamp with time zone,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT article_check CHECK ((((status)::text <> 'PUBLISHED'::text) OR (published_at IS NOT NULL))),
    CONSTRAINT article_status_check CHECK (((status)::text = ANY (ARRAY[('DRAFT'::character varying)::text, ('PUBLISHED'::character varying)::text, ('ARCHIVED'::character varying)::text])))
);


--
-- Name: article_article_id_seq; Type: SEQUENCE; Schema: barbershop; Owner: -
--

ALTER TABLE barbershop.article ALTER COLUMN article_id ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME barbershop.article_article_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: article_service; Type: TABLE; Schema: barbershop; Owner: -
--

CREATE TABLE barbershop.article_service (
    article_id bigint NOT NULL,
    service_id bigint NOT NULL
);


--
-- Name: badge_rule; Type: TABLE; Schema: barbershop; Owner: -
--

CREATE TABLE barbershop.badge_rule (
    badge_rule_id bigint NOT NULL,
    name character varying(100) NOT NULL,
    icon_url character varying(2048),
    minimum_review_count integer NOT NULL,
    minimum_average_rating numeric(3,2) NOT NULL,
    rank_order integer NOT NULL,
    status character varying(20) DEFAULT 'INACTIVE'::character varying NOT NULL,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    commission_bonus_percent numeric(5,2) DEFAULT 0 NOT NULL,
    CONSTRAINT badge_rule_minimum_average_rating_check CHECK (((minimum_average_rating >= (1)::numeric) AND (minimum_average_rating <= (5)::numeric))),
    CONSTRAINT badge_rule_minimum_review_count_check CHECK ((minimum_review_count > 0)),
    CONSTRAINT badge_rule_status_check CHECK (((status)::text = ANY (ARRAY[('ACTIVE'::character varying)::text, ('INACTIVE'::character varying)::text]))),
    CONSTRAINT ck_badge_rule_commission_bonus_percent CHECK (((commission_bonus_percent >= (0)::numeric) AND (commission_bonus_percent <= (100)::numeric)))
);


--
-- Name: badge_rule_badge_rule_id_seq; Type: SEQUENCE; Schema: barbershop; Owner: -
--

ALTER TABLE barbershop.badge_rule ALTER COLUMN badge_rule_id ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME barbershop.badge_rule_badge_rule_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: barber; Type: TABLE; Schema: barbershop; Owner: -
--

CREATE TABLE barbershop.barber (
    barber_id bigint NOT NULL,
    branch_id bigint NOT NULL,
    barber_level_id bigint,
    avatar_url character varying(2048),
    bio text,
    career_started_on date,
    instagram_url character varying(2048),
    status character varying(20) DEFAULT 'ACTIVE'::character varying NOT NULL,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT barber_status_check CHECK (((status)::text = ANY (ARRAY[('ACTIVE'::character varying)::text, ('INACTIVE'::character varying)::text])))
);


--
-- Name: barber_commission; Type: TABLE; Schema: barbershop; Owner: -
--

CREATE TABLE barbershop.barber_commission (
    barber_commission_id bigint NOT NULL,
    appointment_service_id bigint NOT NULL,
    appointment_detail_id bigint NOT NULL,
    barber_id bigint NOT NULL,
    commission_percent numeric(5,2),
    earned_at timestamp with time zone NOT NULL,
    earned_month date NOT NULL,
    is_combo_snapshot boolean,
    base_percent numeric(5,2),
    shift_percent numeric(5,2),
    badge_percent numeric(5,2),
    level_percent numeric(5,2),
    CONSTRAINT barber_commission_badge_percent_check CHECK (((badge_percent >= (0)::numeric) AND (badge_percent <= (100)::numeric))),
    CONSTRAINT barber_commission_base_percent_check CHECK (((base_percent >= (0)::numeric) AND (base_percent <= (100)::numeric))),
    CONSTRAINT barber_commission_level_percent_check CHECK (((level_percent >= (0)::numeric) AND (level_percent <= (100)::numeric))),
    CONSTRAINT barber_commission_shift_percent_check CHECK (((shift_percent >= (0)::numeric) AND (shift_percent <= (100)::numeric)))
);


--
-- Name: barber_commission_barber_commission_id_seq; Type: SEQUENCE; Schema: barbershop; Owner: -
--

ALTER TABLE barbershop.barber_commission ALTER COLUMN barber_commission_id ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME barbershop.barber_commission_barber_commission_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: barber_commission_payout; Type: TABLE; Schema: barbershop; Owner: -
--

CREATE TABLE barbershop.barber_commission_payout (
    barber_commission_payout_id bigint NOT NULL,
    barber_commission_id bigint NOT NULL,
    admin_id bigint NOT NULL,
    amount numeric(14,0) NOT NULL,
    paid_at timestamp with time zone NOT NULL,
    reference character varying(100) NOT NULL,
    CONSTRAINT ck_barber_commission_payout_positive CHECK ((amount > (0)::numeric))
);


--
-- Name: barber_commission_payout_barber_commission_payout_id_seq; Type: SEQUENCE; Schema: barbershop; Owner: -
--

ALTER TABLE barbershop.barber_commission_payout ALTER COLUMN barber_commission_payout_id ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME barbershop.barber_commission_payout_barber_commission_payout_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: barber_leave; Type: TABLE; Schema: barbershop; Owner: -
--

CREATE TABLE barbershop.barber_leave (
    barber_leave_id bigint NOT NULL,
    barber_id bigint NOT NULL,
    starts_at timestamp with time zone NOT NULL,
    ends_at timestamp with time zone NOT NULL,
    reason text NOT NULL,
    status character varying(20) DEFAULT 'PENDING'::character varying NOT NULL,
    reviewed_by bigint,
    reviewed_at timestamp with time zone,
    decision_note text,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT leave_request_check CHECK ((starts_at < ends_at)),
    CONSTRAINT leave_request_check1 CHECK ((((status)::text <> ALL (ARRAY[('APPROVED'::character varying)::text, ('REJECTED'::character varying)::text])) OR ((reviewed_by IS NOT NULL) AND (reviewed_at IS NOT NULL)))),
    CONSTRAINT leave_request_status_check CHECK (((status)::text = ANY (ARRAY[('PENDING'::character varying)::text, ('APPROVED'::character varying)::text, ('REJECTED'::character varying)::text, ('CANCELLED'::character varying)::text])))
);


--
-- Name: barber_level; Type: TABLE; Schema: barbershop; Owner: -
--

CREATE TABLE barbershop.barber_level (
    barber_level_id bigint NOT NULL,
    name character varying(100) NOT NULL,
    description text,
    rank_order integer NOT NULL,
    status character varying(20) DEFAULT 'ACTIVE'::character varying NOT NULL,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    commission_bonus_percent numeric(5,2) DEFAULT 0 NOT NULL,
    CONSTRAINT barber_level_commission_bonus_percent_check CHECK (((commission_bonus_percent >= (0)::numeric) AND (commission_bonus_percent <= (100)::numeric))),
    CONSTRAINT barber_level_status_check CHECK (((status)::text = ANY (ARRAY[('ACTIVE'::character varying)::text, ('INACTIVE'::character varying)::text])))
);


--
-- Name: barber_level_barber_level_id_seq; Type: SEQUENCE; Schema: barbershop; Owner: -
--

ALTER TABLE barbershop.barber_level ALTER COLUMN barber_level_id ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME barbershop.barber_level_barber_level_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: barber_pay_rate; Type: TABLE; Schema: barbershop; Owner: -
--

CREATE TABLE barbershop.barber_pay_rate (
    barber_pay_rate_id bigint NOT NULL,
    barber_id bigint NOT NULL,
    service_stage_id bigint NOT NULL,
    effective_from date NOT NULL,
    commission_percent numeric(5,2) NOT NULL,
    updated_at timestamp with time zone NOT NULL,
    effective_to date,
    CONSTRAINT ck_barber_pay_rate_percent CHECK (((commission_percent >= (0)::numeric) AND (commission_percent <= (100)::numeric)))
);


--
-- Name: barber_pay_rate_barber_pay_rate_id_seq; Type: SEQUENCE; Schema: barbershop; Owner: -
--

ALTER TABLE barbershop.barber_pay_rate ALTER COLUMN barber_pay_rate_id ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME barbershop.barber_pay_rate_barber_pay_rate_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: barber_portfolio; Type: TABLE; Schema: barbershop; Owner: -
--

CREATE TABLE barbershop.barber_portfolio (
    barber_portfolio_id bigint NOT NULL,
    barber_id bigint NOT NULL,
    title character varying(150) NOT NULL,
    image_url character varying(2048) NOT NULL,
    caption text,
    sort_order integer DEFAULT 0 NOT NULL,
    status character varying(20) DEFAULT 'DRAFT'::character varying NOT NULL,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT barber_portfolio_status_check CHECK (((status)::text = ANY (ARRAY[('DRAFT'::character varying)::text, ('PUBLISHED'::character varying)::text, ('ARCHIVED'::character varying)::text])))
);


--
-- Name: barber_portfolio_barber_portfolio_id_seq; Type: SEQUENCE; Schema: barbershop; Owner: -
--

ALTER TABLE barbershop.barber_portfolio ALTER COLUMN barber_portfolio_id ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME barbershop.barber_portfolio_barber_portfolio_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: barber_schedule; Type: TABLE; Schema: barbershop; Owner: -
--

CREATE TABLE barbershop.barber_schedule (
    barber_schedule_id bigint NOT NULL,
    barber_id bigint NOT NULL,
    appointment_detail_id bigint,
    schedule_template_id bigint,
    barber_leave_id bigint,
    starts_at timestamp with time zone NOT NULL,
    ends_at timestamp with time zone NOT NULL,
    type character varying(20) NOT NULL,
    status character varying(20) DEFAULT 'ACTIVE'::character varying NOT NULL,
    note text,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT barber_schedule_check CHECK ((starts_at < ends_at)),
    CONSTRAINT barber_schedule_check1 CHECK ((((type)::text = 'BOOKING'::text) = (appointment_detail_id IS NOT NULL))),
    CONSTRAINT barber_schedule_check2 CHECK (((schedule_template_id IS NULL) OR ((type)::text = ANY (ARRAY[('WORKING'::character varying)::text, ('BREAK'::character varying)::text])))),
    CONSTRAINT barber_schedule_check3 CHECK (((barber_leave_id IS NULL) OR ((type)::text = 'LEAVE'::text))),
    CONSTRAINT barber_schedule_status_check CHECK (((status)::text = ANY (ARRAY[('ACTIVE'::character varying)::text, ('CANCELLED'::character varying)::text]))),
    CONSTRAINT barber_schedule_type_check CHECK (((type)::text = ANY (ARRAY[('WORKING'::character varying)::text, ('BOOKING'::character varying)::text, ('BREAK'::character varying)::text, ('LEAVE'::character varying)::text, ('PERSONAL'::character varying)::text])))
);


--
-- Name: barber_schedule_barber_schedule_id_seq; Type: SEQUENCE; Schema: barbershop; Owner: -
--

ALTER TABLE barbershop.barber_schedule ALTER COLUMN barber_schedule_id ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME barbershop.barber_schedule_barber_schedule_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: barber_service; Type: TABLE; Schema: barbershop; Owner: -
--

CREATE TABLE barbershop.barber_service (
    barber_id bigint NOT NULL,
    service_id bigint NOT NULL
);


--
-- Name: barber_specialty; Type: TABLE; Schema: barbershop; Owner: -
--

CREATE TABLE barbershop.barber_specialty (
    barber_id bigint NOT NULL,
    specialty_id bigint NOT NULL
);


--
-- Name: booking_hold; Type: TABLE; Schema: barbershop; Owner: -
--

CREATE TABLE barbershop.booking_hold (
    booking_hold_id bigint NOT NULL,
    appointment_id bigint NOT NULL,
    required_amount numeric(14,2) NOT NULL,
    created_at timestamp with time zone NOT NULL,
    expires_at timestamp with time zone NOT NULL,
    status character varying(20) NOT NULL,
    resolved_at timestamp with time zone,
    CONSTRAINT booking_hold_check CHECK ((expires_at > created_at)),
    CONSTRAINT booking_hold_required_amount_check CHECK ((required_amount > (0)::numeric)),
    CONSTRAINT booking_hold_status_check CHECK (((status)::text = ANY (ARRAY[('WAITING'::character varying)::text, ('PAID'::character varying)::text, ('EXPIRED'::character varying)::text, ('WAIVED'::character varying)::text])))
);


--
-- Name: booking_hold_booking_hold_id_seq; Type: SEQUENCE; Schema: barbershop; Owner: -
--

ALTER TABLE barbershop.booking_hold ALTER COLUMN booking_hold_id ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME barbershop.booking_hold_booking_hold_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: branch; Type: TABLE; Schema: barbershop; Owner: -
--

CREATE TABLE barbershop.branch (
    branch_id bigint NOT NULL,
    name character varying(150) NOT NULL,
    address character varying(500) NOT NULL,
    phone character varying(20) NOT NULL,
    email character varying(254),
    timezone character varying(60) DEFAULT 'Asia/Ho_Chi_Minh'::character varying NOT NULL,
    cancellation_notice_minutes integer DEFAULT 120 NOT NULL,
    status character varying(20) DEFAULT 'ACTIVE'::character varying NOT NULL,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    payroll_shift_tiers jsonb,
    CONSTRAINT branch_cancellation_notice_minutes_check CHECK ((cancellation_notice_minutes >= 0)),
    CONSTRAINT branch_status_check CHECK (((status)::text = ANY (ARRAY[('ACTIVE'::character varying)::text, ('INACTIVE'::character varying)::text])))
);


--
-- Name: branch_branch_id_seq; Type: SEQUENCE; Schema: barbershop; Owner: -
--

ALTER TABLE barbershop.branch ALTER COLUMN branch_id ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME barbershop.branch_branch_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: branch_daily_roster; Type: TABLE; Schema: barbershop; Owner: -
--

CREATE TABLE barbershop.branch_daily_roster (
    branch_daily_roster_id bigint NOT NULL,
    branch_id bigint NOT NULL,
    roster_date date NOT NULL,
    first_barber_id bigint NOT NULL,
    second_barber_id bigint NOT NULL,
    CONSTRAINT ck_branch_daily_roster_distinct CHECK ((first_barber_id <> second_barber_id))
);


--
-- Name: branch_daily_roster_branch_daily_roster_id_seq; Type: SEQUENCE; Schema: barbershop; Owner: -
--

ALTER TABLE barbershop.branch_daily_roster ALTER COLUMN branch_daily_roster_id ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME barbershop.branch_daily_roster_branch_daily_roster_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: branch_opening_hour; Type: TABLE; Schema: barbershop; Owner: -
--

CREATE TABLE barbershop.branch_opening_hour (
    branch_opening_hour_id bigint NOT NULL,
    branch_id bigint NOT NULL,
    day_of_week integer NOT NULL,
    opens_at time without time zone NOT NULL,
    closes_at time without time zone NOT NULL,
    effective_from date NOT NULL,
    effective_to date,
    status character varying(20) NOT NULL,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT branch_opening_hour_check CHECK ((closes_at > opens_at)),
    CONSTRAINT branch_opening_hour_check1 CHECK ((effective_to >= effective_from)),
    CONSTRAINT branch_opening_hour_day_of_week_check CHECK (((day_of_week >= 1) AND (day_of_week <= 7))),
    CONSTRAINT branch_opening_hour_status_check CHECK (((status)::text = ANY (ARRAY[('ACTIVE'::character varying)::text, ('CANCELLED'::character varying)::text])))
);


--
-- Name: branch_opening_hour_branch_opening_hour_id_seq; Type: SEQUENCE; Schema: barbershop; Owner: -
--

ALTER TABLE barbershop.branch_opening_hour ALTER COLUMN branch_opening_hour_id ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME barbershop.branch_opening_hour_branch_opening_hour_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: branch_schedule; Type: TABLE; Schema: barbershop; Owner: -
--

CREATE TABLE barbershop.branch_schedule (
    branch_schedule_id bigint NOT NULL,
    branch_id bigint NOT NULL,
    starts_at timestamp with time zone NOT NULL,
    ends_at timestamp with time zone NOT NULL,
    type character varying(20) NOT NULL,
    status character varying(20) DEFAULT 'ACTIVE'::character varying NOT NULL,
    note text,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT branch_schedule_check CHECK ((starts_at < ends_at)),
    CONSTRAINT branch_schedule_status_check CHECK (((status)::text = ANY (ARRAY[('ACTIVE'::character varying)::text, ('CANCELLED'::character varying)::text]))),
    CONSTRAINT branch_schedule_type_check CHECK (((type)::text = ANY (ARRAY[('OPEN'::character varying)::text, ('CLOSED'::character varying)::text])))
);


--
-- Name: branch_schedule_branch_schedule_id_seq; Type: SEQUENCE; Schema: barbershop; Owner: -
--

ALTER TABLE barbershop.branch_schedule ALTER COLUMN branch_schedule_id ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME barbershop.branch_schedule_branch_schedule_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: certification; Type: TABLE; Schema: barbershop; Owner: -
--

CREATE TABLE barbershop.certification (
    certification_id bigint NOT NULL,
    barber_id bigint NOT NULL,
    name character varying(150) NOT NULL,
    issuer character varying(150),
    issued_on date,
    expires_on date,
    certificate_url character varying(2048),
    verification_status character varying(20) DEFAULT 'PENDING'::character varying NOT NULL,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT certification_check CHECK (((expires_on IS NULL) OR (issued_on IS NULL) OR (expires_on >= issued_on))),
    CONSTRAINT certification_verification_status_check CHECK (((verification_status)::text = ANY (ARRAY[('PENDING'::character varying)::text, ('VERIFIED'::character varying)::text, ('REJECTED'::character varying)::text])))
);


--
-- Name: certification_certification_id_seq; Type: SEQUENCE; Schema: barbershop; Owner: -
--

ALTER TABLE barbershop.certification ALTER COLUMN certification_id ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME barbershop.certification_certification_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: customer; Type: TABLE; Schema: barbershop; Owner: -
--

CREATE TABLE barbershop.customer (
    customer_id bigint NOT NULL,
    favorite_barber_id bigint,
    customer_tier_id bigint,
    default_hair_note text,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL
);


--
-- Name: customer_tier; Type: TABLE; Schema: barbershop; Owner: -
--

CREATE TABLE barbershop.customer_tier (
    customer_tier_id bigint NOT NULL,
    name character varying(80) NOT NULL,
    description text,
    status character varying(20) DEFAULT 'ACTIVE'::character varying NOT NULL,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT customer_tier_status_check CHECK (((status)::text = ANY (ARRAY[('ACTIVE'::character varying)::text, ('INACTIVE'::character varying)::text])))
);


--
-- Name: customer_tier_customer_tier_id_seq; Type: SEQUENCE; Schema: barbershop; Owner: -
--

ALTER TABLE barbershop.customer_tier ALTER COLUMN customer_tier_id ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME barbershop.customer_tier_customer_tier_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: leave_request_leave_request_id_seq; Type: SEQUENCE; Schema: barbershop; Owner: -
--

ALTER TABLE barbershop.barber_leave ALTER COLUMN barber_leave_id ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME barbershop.leave_request_leave_request_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: notification; Type: TABLE; Schema: barbershop; Owner: -
--

CREATE TABLE barbershop.notification (
    notification_id bigint NOT NULL,
    appointment_schedule_id bigint NOT NULL,
    channel character varying(20) NOT NULL,
    type character varying(20) NOT NULL,
    destination character varying(254) NOT NULL,
    payload text NOT NULL,
    scheduled_at timestamp with time zone NOT NULL,
    sent_at timestamp with time zone,
    status character varying(20) DEFAULT 'PENDING'::character varying NOT NULL,
    attempt_count integer DEFAULT 0 NOT NULL,
    idempotency_key character varying(100) NOT NULL,
    provider_reference character varying(150),
    last_error text,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT notification_attempt_count_check CHECK ((attempt_count >= 0)),
    CONSTRAINT notification_channel_check CHECK (((channel)::text = ANY (ARRAY[('SMS'::character varying)::text, ('ZALO'::character varying)::text, ('EMAIL'::character varying)::text]))),
    CONSTRAINT notification_check CHECK ((((status)::text <> 'SENT'::text) OR (sent_at IS NOT NULL))),
    CONSTRAINT notification_status_check CHECK (((status)::text = ANY (ARRAY[('PENDING'::character varying)::text, ('SENT'::character varying)::text, ('FAILED'::character varying)::text, ('CANCELLED'::character varying)::text]))),
    CONSTRAINT notification_type_check CHECK (((type)::text = ANY (ARRAY['BOOKED'::text, 'CONFIRMATION'::text, 'REMINDER'::text, 'CHANGED'::text, 'CANCELLED'::text])))
);


--
-- Name: notification_notification_id_seq; Type: SEQUENCE; Schema: barbershop; Owner: -
--

ALTER TABLE barbershop.notification ALTER COLUMN notification_id ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME barbershop.notification_notification_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: password_reset_token; Type: TABLE; Schema: barbershop; Owner: -
--

CREATE TABLE barbershop.password_reset_token (
    password_reset_token_id bigint NOT NULL,
    account_id bigint NOT NULL,
    token_hash character varying(255) NOT NULL,
    expires_at timestamp with time zone NOT NULL,
    used_at timestamp with time zone,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL
);


--
-- Name: password_reset_token_password_reset_token_id_seq; Type: SEQUENCE; Schema: barbershop; Owner: -
--

ALTER TABLE barbershop.password_reset_token ALTER COLUMN password_reset_token_id ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME barbershop.password_reset_token_password_reset_token_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: payment; Type: TABLE; Schema: barbershop; Owner: -
--

CREATE TABLE barbershop.payment (
    payment_id bigint NOT NULL,
    appointment_id bigint NOT NULL,
    original_payment_id bigint,
    amount numeric(14,2) NOT NULL,
    method character varying(20) NOT NULL,
    type character varying(20) DEFAULT 'COLLECTION'::character varying NOT NULL,
    status character varying(20) DEFAULT 'PENDING'::character varying NOT NULL,
    transaction_reference character varying(100),
    idempotency_key character varying(100) NOT NULL,
    paid_at timestamp with time zone,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT payment_amount_check CHECK ((amount > (0)::numeric)),
    CONSTRAINT payment_check CHECK ((((type)::text = 'REFUND'::text) = (original_payment_id IS NOT NULL))),
    CONSTRAINT payment_check1 CHECK ((((status)::text <> 'SUCCEEDED'::text) OR (paid_at IS NOT NULL))),
    CONSTRAINT payment_check2 CHECK (((original_payment_id IS NULL) OR (original_payment_id <> payment_id))),
    CONSTRAINT payment_method_check CHECK (((method)::text = ANY (ARRAY['CASH'::text, 'BANK_TRANSFER'::text, 'CARD'::text, 'EWALLET'::text]))),
    CONSTRAINT payment_status_check CHECK (((status)::text = ANY (ARRAY[('PENDING'::character varying)::text, ('SUCCEEDED'::character varying)::text, ('FAILED'::character varying)::text]))),
    CONSTRAINT payment_type_check CHECK (((type)::text = ANY (ARRAY[('COLLECTION'::character varying)::text, ('REFUND'::character varying)::text])))
);


--
-- Name: payment_allocation; Type: TABLE; Schema: barbershop; Owner: -
--

CREATE TABLE barbershop.payment_allocation (
    payment_id bigint NOT NULL,
    appointment_service_id bigint NOT NULL,
    amount numeric(14,2) NOT NULL,
    CONSTRAINT payment_allocation_amount_check CHECK ((amount > (0)::numeric))
);


--
-- Name: payment_payment_id_seq; Type: SEQUENCE; Schema: barbershop; Owner: -
--

ALTER TABLE barbershop.payment ALTER COLUMN payment_id ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME barbershop.payment_payment_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: review; Type: TABLE; Schema: barbershop; Owner: -
--

CREATE TABLE barbershop.review (
    review_id bigint NOT NULL,
    appointment_detail_id bigint NOT NULL,
    rating numeric(2,1) NOT NULL,
    comment text,
    status character varying(20) DEFAULT 'PUBLISHED'::character varying NOT NULL,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT ck_review_rating_half_step CHECK (((rating >= 1.0) AND (rating <= 5.0) AND ((rating * (2)::numeric) = floor((rating * (2)::numeric))))),
    CONSTRAINT review_status_check CHECK (((status)::text = ANY (ARRAY[('PUBLISHED'::character varying)::text, ('HIDDEN'::character varying)::text])))
);


--
-- Name: review_review_id_seq; Type: SEQUENCE; Schema: barbershop; Owner: -
--

ALTER TABLE barbershop.review ALTER COLUMN review_id ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME barbershop.review_review_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: schedule_template; Type: TABLE; Schema: barbershop; Owner: -
--

CREATE TABLE barbershop.schedule_template (
    schedule_template_id bigint NOT NULL,
    barber_id bigint NOT NULL,
    day_of_week smallint NOT NULL,
    starts_local time without time zone NOT NULL,
    ends_local time without time zone NOT NULL,
    type character varying(20) NOT NULL,
    effective_from date NOT NULL,
    effective_to date,
    status character varying(20) DEFAULT 'ACTIVE'::character varying NOT NULL,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT schedule_template_check CHECK ((starts_local < ends_local)),
    CONSTRAINT schedule_template_check1 CHECK (((effective_to IS NULL) OR (effective_to >= effective_from))),
    CONSTRAINT schedule_template_day_of_week_check CHECK (((day_of_week >= 1) AND (day_of_week <= 7))),
    CONSTRAINT schedule_template_status_check CHECK (((status)::text = ANY (ARRAY[('ACTIVE'::character varying)::text, ('INACTIVE'::character varying)::text]))),
    CONSTRAINT schedule_template_type_check CHECK (((type)::text = ANY (ARRAY[('WORKING'::character varying)::text, ('BREAK'::character varying)::text])))
);


--
-- Name: schedule_template_schedule_template_id_seq; Type: SEQUENCE; Schema: barbershop; Owner: -
--

ALTER TABLE barbershop.schedule_template ALTER COLUMN schedule_template_id ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME barbershop.schedule_template_schedule_template_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: service; Type: TABLE; Schema: barbershop; Owner: -
--

CREATE TABLE barbershop.service (
    service_id bigint NOT NULL,
    branch_id bigint NOT NULL,
    service_category_id bigint NOT NULL,
    name character varying(150) NOT NULL,
    description text,
    base_price numeric(14,2) NOT NULL,
    image_url character varying(2048),
    is_combo boolean DEFAULT false NOT NULL,
    status character varying(20) DEFAULT 'ACTIVE'::character varying NOT NULL,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT service_base_price_check CHECK ((base_price >= (0)::numeric)),
    CONSTRAINT service_status_check CHECK (((status)::text = ANY (ARRAY[('ACTIVE'::character varying)::text, ('INACTIVE'::character varying)::text])))
);


--
-- Name: service_category; Type: TABLE; Schema: barbershop; Owner: -
--

CREATE TABLE barbershop.service_category (
    service_category_id bigint NOT NULL,
    name character varying(100) NOT NULL,
    description text,
    status character varying(20) DEFAULT 'ACTIVE'::character varying NOT NULL,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT service_category_status_check CHECK (((status)::text = ANY (ARRAY[('ACTIVE'::character varying)::text, ('INACTIVE'::character varying)::text])))
);


--
-- Name: service_category_service_category_id_seq; Type: SEQUENCE; Schema: barbershop; Owner: -
--

ALTER TABLE barbershop.service_category ALTER COLUMN service_category_id ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME barbershop.service_category_service_category_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: service_combo_item; Type: TABLE; Schema: barbershop; Owner: -
--

CREATE TABLE barbershop.service_combo_item (
    combo_service_id bigint NOT NULL,
    child_service_id bigint NOT NULL,
    "position" integer NOT NULL,
    CONSTRAINT service_combo_item_check CHECK ((combo_service_id <> child_service_id)),
    CONSTRAINT service_combo_item_position_check CHECK (("position" >= 0))
);


--
-- Name: service_level_price; Type: TABLE; Schema: barbershop; Owner: -
--

CREATE TABLE barbershop.service_level_price (
    service_level_price_id bigint NOT NULL,
    service_id bigint NOT NULL,
    barber_level_id bigint NOT NULL,
    price numeric(14,2) NOT NULL,
    status character varying(20) DEFAULT 'ACTIVE'::character varying NOT NULL,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT service_level_price_price_check CHECK ((price >= (0)::numeric)),
    CONSTRAINT service_level_price_status_check CHECK (((status)::text = ANY (ARRAY[('ACTIVE'::character varying)::text, ('INACTIVE'::character varying)::text])))
);


--
-- Name: service_level_price_service_level_price_id_seq; Type: SEQUENCE; Schema: barbershop; Owner: -
--

ALTER TABLE barbershop.service_level_price ALTER COLUMN service_level_price_id ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME barbershop.service_level_price_service_level_price_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: service_service_id_seq; Type: SEQUENCE; Schema: barbershop; Owner: -
--

ALTER TABLE barbershop.service ALTER COLUMN service_id ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME barbershop.service_service_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: service_stage; Type: TABLE; Schema: barbershop; Owner: -
--

CREATE TABLE barbershop.service_stage (
    service_stage_id bigint NOT NULL,
    service_id bigint NOT NULL,
    name character varying(150) NOT NULL,
    description text,
    sequence_order integer NOT NULL,
    estimated_duration_minutes integer NOT NULL,
    minimum_gap_minutes integer DEFAULT 0 NOT NULL,
    is_required boolean DEFAULT true NOT NULL,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    commission_base_amount numeric(14,2),
    restrict_barbers boolean,
    CONSTRAINT service_stage_estimated_duration_minutes_check CHECK ((estimated_duration_minutes > 0)),
    CONSTRAINT service_stage_minimum_gap_minutes_check CHECK ((minimum_gap_minutes >= 0)),
    CONSTRAINT service_stage_sequence_order_check CHECK ((sequence_order > 0))
);


--
-- Name: service_stage_barber; Type: TABLE; Schema: barbershop; Owner: -
--

CREATE TABLE barbershop.service_stage_barber (
    service_stage_id bigint NOT NULL,
    barber_id bigint NOT NULL
);


--
-- Name: service_stage_service_stage_id_seq; Type: SEQUENCE; Schema: barbershop; Owner: -
--

ALTER TABLE barbershop.service_stage ALTER COLUMN service_stage_id ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME barbershop.service_stage_service_stage_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: specialty; Type: TABLE; Schema: barbershop; Owner: -
--

CREATE TABLE barbershop.specialty (
    specialty_id bigint NOT NULL,
    name character varying(100) NOT NULL,
    description text,
    status character varying(20) DEFAULT 'ACTIVE'::character varying NOT NULL,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT specialty_status_check CHECK (((status)::text = ANY (ARRAY[('ACTIVE'::character varying)::text, ('INACTIVE'::character varying)::text])))
);


--
-- Name: specialty_specialty_id_seq; Type: SEQUENCE; Schema: barbershop; Owner: -
--

ALTER TABLE barbershop.specialty ALTER COLUMN specialty_id ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME barbershop.specialty_specialty_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Data for Name: account; Type: TABLE DATA; Schema: barbershop; Owner: -
--

INSERT INTO barbershop.account VALUES (7, '0900000006', '$2a$10$A0VOGfnobHfftWhxjPEG6.CulOM85cNHVUV1PHdkDjBiVXq1DIvmC', 'Trần Tuấn Khang', 'khang.barber@4m1w.local', 'ACTIVE', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.account VALUES (8, '0900000007', '$2a$10$A0VOGfnobHfftWhxjPEG6.CulOM85cNHVUV1PHdkDjBiVXq1DIvmC', 'Lê Anh Tuấn', 'tuan.barber@4m1w.local', 'ACTIVE', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.account VALUES (9, '0900000008', '$2a$10$A0VOGfnobHfftWhxjPEG6.CulOM85cNHVUV1PHdkDjBiVXq1DIvmC', 'Nguyễn Hoàng Nam', 'nam.khach@4m1w.local', 'ACTIVE', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.account VALUES (1, '0900000001', '$2a$10$A0VOGfnobHfftWhxjPEG6.CulOM85cNHVUV1PHdkDjBiVXq1DIvmC', 'Nguyễn Minh Quân', 'admin.test@4m1w.local', 'ACTIVE', '2026-12-10 19:02:22.702877+07', '2026-12-11 06:10:52.746497+07');
INSERT INTO barbershop.account VALUES (3, '0900000003', '$2a$10$A0VOGfnobHfftWhxjPEG6.CulOM85cNHVUV1PHdkDjBiVXq1DIvmC', 'Võ Quốc Bảo', 'khach2.test@4m1w.local', 'ACTIVE', '2026-12-10 19:02:22.702877+07', '2026-12-11 06:10:52.746497+07');
INSERT INTO barbershop.account VALUES (4, '0900000004', '$2a$10$A0VOGfnobHfftWhxjPEG6.CulOM85cNHVUV1PHdkDjBiVXq1DIvmC', 'Hoàng Minh Khôi', 'tho1.test@4m1w.local', 'ACTIVE', '2026-12-10 19:02:22.702877+07', '2026-12-11 06:10:52.746497+07');
INSERT INTO barbershop.account VALUES (5, '0900000005', '$2a$10$A0VOGfnobHfftWhxjPEG6.CulOM85cNHVUV1PHdkDjBiVXq1DIvmC', 'Nguyễn Đức Minh', 'tho2.test@4m1w.local', 'ACTIVE', '2026-12-10 19:02:22.702877+07', '2026-12-11 06:10:52.746497+07');
INSERT INTO barbershop.account VALUES (6, '0938145188', '$2a$10$nQmZ.J6J2/ACKgKKtfSvquOMPWIv8H2V.Rvw5faFKv8sRwrzhcvmW', 'Dương Khởi Minh', 'hominhlanhat123@gmail.com', 'ACTIVE', '2026-12-10 19:27:36.812873+07', '2026-12-11 06:10:52.746497+07');
INSERT INTO barbershop.account VALUES (2, '0900000002', '$2a$10$A0VOGfnobHfftWhxjPEG6.CulOM85cNHVUV1PHdkDjBiVXq1DIvmC', 'Phạm gia Huy', 'khach1.test@4m1w.local', 'ACTIVE', '2026-12-10 19:02:22.702877+07', '2026-12-11 07:52:02.111228+07');
INSERT INTO barbershop.account VALUES (10, '0968097907', '$2a$10$1Bi2EF8IiNCcRsWYkDjLruPnVdnO43RFy02K2qSPbVsta2YEn4.L.', 'Ngô Hoàng Trường Đạt', 'ngohoangtruongdat2@gmail.com', 'ACTIVE', '2026-12-11 07:53:24.873326+07', '2026-12-11 07:53:24.873326+07');
INSERT INTO barbershop.account VALUES (11, '0365348171', '$2a$10$0NqFaiz6fvoK1wiDDfwA2ec60y9f0fNYKhcDvI/bxktJM27hFJA/K', 'phuong', 'thuphuong78990@gmail.com', 'ACTIVE', '2026-12-11 07:56:05.018457+07', '2026-12-11 07:56:05.018457+07');
INSERT INTO barbershop.account VALUES (12, '0912000999', '$2a$10$VBKKMlrEbYd28H8U218POOeU8zC3aAlBOQzWD69GhPGu2htnyvKq.', 'Linh', NULL, 'ACTIVE', '2026-12-15 23:48:00.609367+07', '2026-12-16 07:58:35.491071+07');


--
-- Data for Name: admin; Type: TABLE DATA; Schema: barbershop; Owner: -
--

INSERT INTO barbershop.admin VALUES (1, '2026-12-10 19:02:22.702877+07', '2026-12-10 19:02:22.702877+07');


--
-- Data for Name: appointment; Type: TABLE DATA; Schema: barbershop; Owner: -
--

INSERT INTO barbershop.appointment VALUES (15, 'BK-DEMO-011', 9, 2, 'CONFIRMED', 'Nguyễn Hoàng Nam', '0900000008', 'Lịch chi nhánh Quận 1', 120, '2026-12-11 01:57:17.140487+07', NULL, NULL, '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.appointment VALUES (20, 'BH-20261211-6545', 2, 1, 'CANCELLED', 'Phạm Gia Huy', '0900000002', 'Undercut 2 bên cạo sát 3mm, giữ mái dài vừa phải.', 120, '2026-12-11 07:36:48.991967+07', '2026-12-11 07:52:10.346951+07', 'Hết 15 phút giữ chỗ chờ thanh toán.', '2026-12-11 07:36:48.991967+07', '2026-12-11 07:52:14.074901+07');
INSERT INTO barbershop.appointment VALUES (5, 'BK-DEMO-001', 2, 1, 'COMPLETED', 'Phạm Gia Huy', '0900000002', 'Cắt gọn 2 bên', 120, '2026-12-05 01:57:17.140487+07', NULL, NULL, '2026-12-05 01:57:17.140487+07', '2026-12-11 06:10:52.746497+07');
INSERT INTO barbershop.appointment VALUES (8, 'BK-DEMO-004', 2, 1, 'COMPLETED', 'Phạm Gia Huy', '0900000002', 'Thanh toán phần còn lại tại quầy', 120, '2026-12-09 01:57:17.140487+07', NULL, NULL, '2026-12-09 01:57:17.140487+07', '2026-12-11 06:10:52.746497+07');
INSERT INTO barbershop.appointment VALUES (10, 'BK-DEMO-006', 2, 1, 'IN_PROGRESS', 'Phạm Gia Huy', '0900000002', 'Đang ngồi ghế cắt', 120, '2026-12-10 01:57:17.140487+07', NULL, NULL, '2026-12-10 01:57:17.140487+07', '2026-12-11 06:10:52.746497+07');
INSERT INTO barbershop.appointment VALUES (12, 'BK-DEMO-008', 2, 1, 'CONFIRMED', 'Phạm Gia Huy', '0900000002', 'Chiều ghé đúng giờ', 120, '2026-12-11 01:57:17.140487+07', NULL, NULL, '2026-12-11 01:57:17.140487+07', '2026-12-11 06:10:52.746497+07');
INSERT INTO barbershop.appointment VALUES (6, 'BK-DEMO-002', 3, 1, 'COMPLETED', 'Võ Quốc Bảo', '0900000003', 'Mid fade sát', 120, '2026-12-07 01:57:17.140487+07', NULL, NULL, '2026-12-07 01:57:17.140487+07', '2026-12-11 06:10:52.746497+07');
INSERT INTO barbershop.appointment VALUES (7, 'BK-DEMO-003', 3, 1, 'COMPLETED', 'Võ Quốc Bảo', '0900000003', 'Combo thư giãn cuối tuần', 120, '2026-12-08 01:57:17.140487+07', NULL, NULL, '2026-12-08 01:57:17.140487+07', '2026-12-11 06:10:52.746497+07');
INSERT INTO barbershop.appointment VALUES (13, 'BK-DEMO-009', 3, 1, 'PENDING', 'Võ Quốc Bảo', '0900000003', 'Chờ thu cọc giữ chỗ 50.000đ', 120, '2026-12-11 01:57:17.140487+07', NULL, NULL, '2026-12-11 01:57:17.140487+07', '2026-12-11 06:10:52.746497+07');
INSERT INTO barbershop.appointment VALUES (11, 'BK-DEMO-007', 3, 1, 'CONFIRMED', 'Võ Quốc Bảo', '0900000003', 'Ca test bấm Bắt đầu -> Hoàn thành cho Thợ Hai', 120, '2026-12-10 01:57:17.140487+07', NULL, NULL, '2026-12-10 01:57:17.140487+07', '2026-12-11 06:10:52.746497+07');
INSERT INTO barbershop.appointment VALUES (9, 'BK-DEMO-005', 6, 1, 'COMPLETED', 'Dương Khởi Minh', '0938145188', 'Cắt gọn đi tiệc', 120, '2026-12-09 01:57:17.140487+07', NULL, NULL, '2026-12-09 01:57:17.140487+07', '2026-12-11 06:10:52.746497+07');
INSERT INTO barbershop.appointment VALUES (14, 'BK-DEMO-010', 6, 1, 'CANCELLED', 'Dương Khởi Minh', '0938145188', NULL, 120, '2026-12-10 01:57:17.140487+07', '2026-12-10 19:57:17.140487+07', 'Thay đổi kế hoạch cá nhân', '2026-12-10 01:57:17.140487+07', '2026-12-11 06:10:52.746497+07');
INSERT INTO barbershop.appointment VALUES (21, 'BH-20261211-4798', 10, 1, 'CONFIRMED', 'Ngô Hoàng Trường Đạt', '0968097907', '', 120, '2026-12-11 07:54:09.919697+07', NULL, NULL, '2026-12-11 07:54:09.919697+07', '2026-12-11 07:54:09.919697+07');
INSERT INTO barbershop.appointment VALUES (22, 'BH-20261211-8282', 3, 1, 'CONFIRMED', 'Võ Quốc Bảo', '0900000003', 'Tóc dày xoăn nhẹ, ưu tiên tỉa layer thoáng.', 120, '2026-12-11 08:15:28.107509+07', NULL, NULL, '2026-12-11 08:15:28.107509+07', '2026-12-11 08:15:28.107509+07');
INSERT INTO barbershop.appointment VALUES (23, 'BH-20261211-8212', 3, 1, 'CONFIRMED', 'Võ Quốc Bảo', '0900000003', 'Tóc dày xoăn nhẹ, ưu tiên tỉa layer thoáng.', 120, '2026-12-11 08:39:12.293442+07', NULL, NULL, '2026-12-11 08:39:12.293442+07', '2026-12-11 08:39:12.293442+07');
INSERT INTO barbershop.appointment VALUES (24, 'BH-20261211-7658', 10, 1, 'CONFIRMED', 'Ngô Hoàng Trường Đạt', '0968097907', '', 120, '2026-12-11 09:27:07.843873+07', NULL, NULL, '2026-12-11 09:27:07.843873+07', '2026-12-11 09:27:07.843873+07');


--
-- Data for Name: appointment_change_proposal; Type: TABLE DATA; Schema: barbershop; Owner: -
--



--
-- Data for Name: appointment_detail; Type: TABLE DATA; Schema: barbershop; Owner: -
--

INSERT INTO barbershop.appointment_detail VALUES (5, 5, 4, 'Cắt tóc nam cơ bản', '2026-12-06 10:00:00+07', '2026-12-06 10:30:00+07', 'COMPLETED', 'Khách hài lòng form tóc.', '2026-12-05 01:57:17.140487+07', '2026-12-06 10:30:00+07', NULL);
INSERT INTO barbershop.appointment_detail VALUES (6, 6, 4, 'Cắt tóc Fade', '2026-12-08 14:00:00+07', '2026-12-08 14:45:00+07', 'COMPLETED', 'Đã tạo kiểu hoàn chỉnh.', '2026-12-07 01:57:17.140487+07', '2026-12-08 14:45:00+07', NULL);
INSERT INTO barbershop.appointment_detail VALUES (7, 7, 4, 'Chặng 1: Gội xả & Tư vấn form tóc', '2026-12-09 10:00:00+07', '2026-12-09 10:30:00+07', 'COMPLETED', NULL, '2026-12-08 01:57:17.140487+07', '2026-12-09 10:30:00+07', NULL);
INSERT INTO barbershop.appointment_detail VALUES (8, 8, 5, 'Chặng 2: Cắt Fade & Tạo kiểu hoàn thiện', '2026-12-09 10:30:00+07', '2026-12-09 11:15:00+07', 'COMPLETED', NULL, '2026-12-08 01:57:17.140487+07', '2026-12-09 11:15:00+07', NULL);
INSERT INTO barbershop.appointment_detail VALUES (9, 9, 5, 'Cắt tóc Fade', '2026-12-10 16:00:00+07', '2026-12-10 16:45:00+07', 'COMPLETED', 'Hoàn thành đúng hẹn, chờ quầy thu phần còn lại.', '2026-12-09 01:57:17.140487+07', '2026-12-10 16:45:00+07', NULL);
INSERT INTO barbershop.appointment_detail VALUES (10, 10, 7, 'Cắt tóc Fade', '2026-12-10 11:00:00+07', '2026-12-10 11:45:00+07', 'COMPLETED', 'Hoàn thành, hoàn lại 30k voucher khách mới.', '2026-12-09 01:57:17.140487+07', '2026-12-10 11:45:00+07', NULL);
INSERT INTO barbershop.appointment_detail VALUES (11, 11, 4, 'Tạo kiểu Pompadour', '2026-12-11 09:00:00+07', '2026-12-11 09:30:00+07', 'IN_PROGRESS', 'Thợ đang thực hiện tạo kiểu.', '2026-12-10 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07', NULL);
INSERT INTO barbershop.appointment_detail VALUES (13, 13, 4, 'Cắt tóc Fade', '2026-12-11 15:00:00+07', '2026-12-11 15:45:00+07', 'CONFIRMED', NULL, '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07', NULL);
INSERT INTO barbershop.appointment_detail VALUES (14, 14, 7, 'Gội xả & Tư vấn form tóc', '2026-12-12 15:00:00+07', '2026-12-12 15:30:00+07', 'PENDING', NULL, '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07', NULL);
INSERT INTO barbershop.appointment_detail VALUES (15, 15, 5, 'Cắt Fade & Tạo kiểu hoàn thiện', '2026-12-12 15:30:00+07', '2026-12-12 16:15:00+07', 'PENDING', NULL, '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07', NULL);
INSERT INTO barbershop.appointment_detail VALUES (16, 16, 7, 'Gội đầu thư giãn', '2026-12-12 11:00:00+07', '2026-12-12 11:30:00+07', 'CANCELLED', NULL, '2026-12-10 01:57:17.140487+07', '2026-12-10 19:57:17.140487+07', NULL);
INSERT INTO barbershop.appointment_detail VALUES (17, 17, 8, 'Cắt tóc quý ông Quận 1', '2026-12-12 09:30:00+07', '2026-12-12 10:15:00+07', 'CONFIRMED', NULL, '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07', NULL);
INSERT INTO barbershop.appointment_detail VALUES (26, 26, 4, 'Gội đầu thư giãn - Gội đầu thư giãn', '2026-12-11 09:30:00+07', '2026-12-11 10:00:00+07', 'CONFIRMED', '', '2026-12-11 07:54:09.919697+07', '2026-12-11 07:54:09.919697+07', NULL);
INSERT INTO barbershop.appointment_detail VALUES (27, 27, 4, 'Combo Uốn Nhuộm Thời Trang - Xử lý nền & Vào thuốc', '2026-12-11 10:00:00+07', '2026-12-11 10:30:00+07', 'CONFIRMED', '', '2026-12-11 07:54:09.919697+07', '2026-12-11 07:54:09.919697+07', NULL);
INSERT INTO barbershop.appointment_detail VALUES (28, 28, 4, 'Combo Uốn Nhuộm Thời Trang - Xả thuốc & Hấp phục hồi', '2026-12-11 10:30:00+07', '2026-12-11 11:00:00+07', 'CONFIRMED', '', '2026-12-11 07:54:09.919697+07', '2026-12-11 07:54:09.919697+07', NULL);
INSERT INTO barbershop.appointment_detail VALUES (29, 29, 4, 'Combo Uốn Nhuộm Thời Trang - Cắt tỉa & Sấy tạo kiểu', '2026-12-11 11:00:00+07', '2026-12-11 11:30:00+07', 'CONFIRMED', '', '2026-12-11 07:54:09.919697+07', '2026-12-11 07:54:09.919697+07', NULL);
INSERT INTO barbershop.appointment_detail VALUES (30, 30, 4, 'Gội đầu thư giãn - Gội đầu thư giãn', '2026-12-11 17:00:00+07', '2026-12-11 17:30:00+07', 'CONFIRMED', 'Tóc dày xoăn nhẹ, ưu tiên tỉa layer thoáng.', '2026-12-11 08:15:28.107509+07', '2026-12-11 08:15:28.107509+07', NULL);
INSERT INTO barbershop.appointment_detail VALUES (31, 31, 4, 'Tạo kiểu Pompadour - Tạo kiểu Pompadour', '2026-12-11 17:30:00+07', '2026-12-11 18:00:00+07', 'CONFIRMED', 'Tóc dày xoăn nhẹ, ưu tiên tỉa layer thoáng.', '2026-12-11 08:39:12.293442+07', '2026-12-11 08:39:12.293442+07', NULL);
INSERT INTO barbershop.appointment_detail VALUES (32, 32, 5, 'Cắt tóc nam cơ bản - Cắt tóc nam cơ bản', '2026-12-11 13:00:00+07', '2026-12-11 13:30:00+07', 'CONFIRMED', '', '2026-12-11 09:27:07.843873+07', '2026-12-11 09:27:07.843873+07', NULL);
INSERT INTO barbershop.appointment_detail VALUES (33, 33, 5, 'Cắt tóc Fade - Cắt tóc Fade', '2026-12-11 13:30:00+07', '2026-12-11 14:15:00+07', 'CONFIRMED', '', '2026-12-11 09:27:07.843873+07', '2026-12-11 09:27:07.843873+07', NULL);
INSERT INTO barbershop.appointment_detail VALUES (34, 34, 5, 'Combo Uốn Nhuộm Thời Trang - Xử lý nền & Vào thuốc', '2026-12-11 14:15:00+07', '2026-12-11 14:45:00+07', 'CONFIRMED', '', '2026-12-11 09:27:07.843873+07', '2026-12-11 09:27:07.843873+07', NULL);
INSERT INTO barbershop.appointment_detail VALUES (35, 35, 5, 'Combo Uốn Nhuộm Thời Trang - Xả thuốc & Hấp phục hồi', '2026-12-11 14:45:00+07', '2026-12-11 15:15:00+07', 'CONFIRMED', '', '2026-12-11 09:27:07.843873+07', '2026-12-11 09:27:07.843873+07', NULL);
INSERT INTO barbershop.appointment_detail VALUES (36, 36, 5, 'Combo Uốn Nhuộm Thời Trang - Cắt tỉa & Sấy tạo kiểu', '2026-12-11 15:15:00+07', '2026-12-11 15:45:00+07', 'CONFIRMED', '', '2026-12-11 09:27:07.843873+07', '2026-12-11 09:27:07.843873+07', NULL);
INSERT INTO barbershop.appointment_detail VALUES (12, 12, 5, 'Cắt tóc nam cơ bản', '2026-12-11 00:30:00+07', '2026-12-11 01:00:00+07', 'CONFIRMED', 'Đã cọc, sẵn sàng phục vụ.', '2026-12-10 01:57:17.140487+07', '2026-12-11 02:06:34.339094+07', NULL);
INSERT INTO barbershop.appointment_detail VALUES (24, 24, 5, 'Combo Gội - Cắt - Tạo Kiểu VIP - Gội xả & Tư vấn form tóc', '2026-12-11 10:00:00+07', '2026-12-11 10:30:00+07', 'CANCELLED', 'Undercut 2 bên cạo sát 3mm, giữ mái dài vừa phải.', '2026-12-11 07:36:48.991967+07', '2026-12-11 07:52:14.074901+07', NULL);
INSERT INTO barbershop.appointment_detail VALUES (25, 25, 5, 'Combo Gội - Cắt - Tạo Kiểu VIP - Cắt Fade & Tạo kiểu hoàn thiện', '2026-12-11 10:30:00+07', '2026-12-11 11:15:00+07', 'CANCELLED', 'Undercut 2 bên cạo sát 3mm, giữ mái dài vừa phải.', '2026-12-11 07:36:48.991967+07', '2026-12-11 07:52:14.074901+07', NULL);


--
-- Data for Name: appointment_schedule; Type: TABLE DATA; Schema: barbershop; Owner: -
--

INSERT INTO barbershop.appointment_schedule VALUES (5, 5, 1, '2026-12-06 10:00:00+07', '2026-12-06 10:30:00+07', 'COMPLETED', NULL, '2026-12-05 01:57:17.140487+07', '2026-12-06 10:30:00+07', NULL);
INSERT INTO barbershop.appointment_schedule VALUES (6, 6, 2, '2026-12-08 14:00:00+07', '2026-12-08 14:45:00+07', 'COMPLETED', NULL, '2026-12-07 01:57:17.140487+07', '2026-12-08 14:45:00+07', NULL);
INSERT INTO barbershop.appointment_schedule VALUES (7, 7, 5, '2026-12-09 10:00:00+07', '2026-12-09 10:30:00+07', 'COMPLETED', NULL, '2026-12-08 01:57:17.140487+07', '2026-12-09 10:30:00+07', NULL);
INSERT INTO barbershop.appointment_schedule VALUES (8, 7, 6, '2026-12-09 10:30:00+07', '2026-12-09 11:15:00+07', 'COMPLETED', NULL, '2026-12-08 01:57:17.140487+07', '2026-12-09 11:15:00+07', NULL);
INSERT INTO barbershop.appointment_schedule VALUES (9, 8, 2, '2026-12-10 16:00:00+07', '2026-12-10 16:45:00+07', 'COMPLETED', NULL, '2026-12-09 01:57:17.140487+07', '2026-12-10 16:45:00+07', NULL);
INSERT INTO barbershop.appointment_schedule VALUES (10, 9, 2, '2026-12-10 11:00:00+07', '2026-12-10 11:45:00+07', 'COMPLETED', NULL, '2026-12-09 01:57:17.140487+07', '2026-12-10 11:45:00+07', NULL);
INSERT INTO barbershop.appointment_schedule VALUES (11, 10, 4, '2026-12-11 09:00:00+07', '2026-12-11 09:30:00+07', 'IN_PROGRESS', NULL, '2026-12-10 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07', NULL);
INSERT INTO barbershop.appointment_schedule VALUES (13, 12, 2, '2026-12-11 15:00:00+07', '2026-12-11 15:45:00+07', 'CONFIRMED', NULL, '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07', NULL);
INSERT INTO barbershop.appointment_schedule VALUES (14, 13, 5, '2026-12-12 15:00:00+07', '2026-12-12 15:30:00+07', 'PENDING', NULL, '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07', NULL);
INSERT INTO barbershop.appointment_schedule VALUES (15, 13, 6, '2026-12-12 15:30:00+07', '2026-12-12 16:15:00+07', 'PENDING', NULL, '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07', NULL);
INSERT INTO barbershop.appointment_schedule VALUES (16, 14, 3, '2026-12-12 11:00:00+07', '2026-12-12 11:30:00+07', 'CANCELLED', NULL, '2026-12-10 01:57:17.140487+07', '2026-12-10 19:57:17.140487+07', NULL);
INSERT INTO barbershop.appointment_schedule VALUES (17, 15, 10, '2026-12-12 09:30:00+07', '2026-12-12 10:15:00+07', 'CONFIRMED', NULL, '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07', NULL);
INSERT INTO barbershop.appointment_schedule VALUES (12, 11, 1, '2026-12-11 00:30:00+07', '2026-12-11 01:00:00+07', 'CONFIRMED', NULL, '2026-12-10 01:57:17.140487+07', '2026-12-11 02:06:34.339094+07', NULL);
INSERT INTO barbershop.appointment_schedule VALUES (24, 20, 5, '2026-12-11 10:00:00+07', '2026-12-11 10:30:00+07', 'CANCELLED', 'Undercut 2 bên cạo sát 3mm, giữ mái dài vừa phải.', '2026-12-11 07:36:48.991967+07', '2026-12-11 07:52:14.074901+07', NULL);
INSERT INTO barbershop.appointment_schedule VALUES (25, 20, 6, '2026-12-11 10:30:00+07', '2026-12-11 11:15:00+07', 'CANCELLED', 'Undercut 2 bên cạo sát 3mm, giữ mái dài vừa phải.', '2026-12-11 07:36:48.991967+07', '2026-12-11 07:52:14.074901+07', NULL);
INSERT INTO barbershop.appointment_schedule VALUES (26, 21, 3, '2026-12-11 09:30:00+07', '2026-12-11 10:00:00+07', 'CONFIRMED', '', '2026-12-11 07:54:09.919697+07', '2026-12-11 07:54:09.919697+07', NULL);
INSERT INTO barbershop.appointment_schedule VALUES (27, 22, 7, '2026-12-11 10:00:00+07', '2026-12-11 10:30:00+07', 'CONFIRMED', '', '2026-12-11 07:54:09.919697+07', '2026-12-11 07:54:09.919697+07', NULL);
INSERT INTO barbershop.appointment_schedule VALUES (28, 22, 8, '2026-12-11 10:30:00+07', '2026-12-11 11:00:00+07', 'CONFIRMED', '', '2026-12-11 07:54:09.919697+07', '2026-12-11 07:54:09.919697+07', NULL);
INSERT INTO barbershop.appointment_schedule VALUES (29, 22, 9, '2026-12-11 11:00:00+07', '2026-12-11 11:30:00+07', 'CONFIRMED', '', '2026-12-11 07:54:09.919697+07', '2026-12-11 07:54:09.919697+07', NULL);
INSERT INTO barbershop.appointment_schedule VALUES (30, 23, 3, '2026-12-11 17:00:00+07', '2026-12-11 17:30:00+07', 'CONFIRMED', 'Tóc dày xoăn nhẹ, ưu tiên tỉa layer thoáng.', '2026-12-11 08:15:28.107509+07', '2026-12-11 08:15:28.107509+07', NULL);
INSERT INTO barbershop.appointment_schedule VALUES (31, 24, 4, '2026-12-11 17:30:00+07', '2026-12-11 18:00:00+07', 'CONFIRMED', 'Tóc dày xoăn nhẹ, ưu tiên tỉa layer thoáng.', '2026-12-11 08:39:12.293442+07', '2026-12-11 08:39:12.293442+07', NULL);
INSERT INTO barbershop.appointment_schedule VALUES (32, 25, 1, '2026-12-11 13:00:00+07', '2026-12-11 13:30:00+07', 'CONFIRMED', '', '2026-12-11 09:27:07.843873+07', '2026-12-11 09:27:07.843873+07', NULL);
INSERT INTO barbershop.appointment_schedule VALUES (33, 26, 2, '2026-12-11 13:30:00+07', '2026-12-11 14:15:00+07', 'CONFIRMED', '', '2026-12-11 09:27:07.843873+07', '2026-12-11 09:27:07.843873+07', NULL);
INSERT INTO barbershop.appointment_schedule VALUES (34, 27, 7, '2026-12-11 14:15:00+07', '2026-12-11 14:45:00+07', 'CONFIRMED', '', '2026-12-11 09:27:07.843873+07', '2026-12-11 09:27:07.843873+07', NULL);
INSERT INTO barbershop.appointment_schedule VALUES (35, 27, 8, '2026-12-11 14:45:00+07', '2026-12-11 15:15:00+07', 'CONFIRMED', '', '2026-12-11 09:27:07.843873+07', '2026-12-11 09:27:07.843873+07', NULL);
INSERT INTO barbershop.appointment_schedule VALUES (36, 27, 9, '2026-12-11 15:15:00+07', '2026-12-11 15:45:00+07', 'CONFIRMED', '', '2026-12-11 09:27:07.843873+07', '2026-12-11 09:27:07.843873+07', NULL);


--
-- Data for Name: appointment_service; Type: TABLE DATA; Schema: barbershop; Owner: -
--

INSERT INTO barbershop.appointment_service VALUES (5, 5, 1, 1, 4, 120000.00, 'Cắt tóc nam cơ bản', 'COMPLETED', '2026-12-05 01:57:17.140487+07', '2026-12-06 10:00:00+07');
INSERT INTO barbershop.appointment_service VALUES (6, 6, 2, 1, 4, 180000.00, 'Cắt tóc Fade', 'COMPLETED', '2026-12-07 01:57:17.140487+07', '2026-12-08 14:00:00+07');
INSERT INTO barbershop.appointment_service VALUES (7, 7, 5, 1, 5, 290000.00, 'Combo Gội - Cắt - Tạo Kiểu VIP', 'COMPLETED', '2026-12-08 01:57:17.140487+07', '2026-12-09 01:57:17.140487+07');
INSERT INTO barbershop.appointment_service VALUES (8, 8, 2, 1, 5, 210000.00, 'Cắt tóc Fade', 'COMPLETED', '2026-12-09 01:57:17.140487+07', '2026-12-10 16:45:00+07');
INSERT INTO barbershop.appointment_service VALUES (9, 9, 2, 1, 7, 150000.00, 'Cắt tóc Fade', 'COMPLETED', '2026-12-09 01:57:17.140487+07', '2026-12-10 11:45:00+07');
INSERT INTO barbershop.appointment_service VALUES (10, 10, 4, 1, 4, 140000.00, 'Tạo kiểu Pompadour', 'IN_PROGRESS', '2026-12-10 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.appointment_service VALUES (12, 12, 2, 1, 4, 180000.00, 'Cắt tóc Fade', 'CONFIRMED', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.appointment_service VALUES (13, 13, 5, 1, 5, 290000.00, 'Combo Gội - Cắt - Tạo Kiểu VIP', 'PENDING', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.appointment_service VALUES (14, 14, 3, 1, 7, 60000.00, 'Gội đầu thư giãn', 'CANCELLED', '2026-12-10 01:57:17.140487+07', '2026-12-10 19:57:17.140487+07');
INSERT INTO barbershop.appointment_service VALUES (15, 15, 7, 1, 8, 180000.00, 'Cắt tóc quý ông Quận 1', 'CONFIRMED', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.appointment_service VALUES (11, 11, 1, 1, 5, 150000.00, 'Cắt tóc nam cơ bản', 'CONFIRMED', '2026-12-10 01:57:17.140487+07', '2026-12-11 02:06:34.339094+07');
INSERT INTO barbershop.appointment_service VALUES (20, 20, 5, 1, 5, 290000.00, 'Combo Gội - Cắt - Tạo Kiểu VIP', 'CANCELLED', '2026-12-11 07:36:48.991967+07', '2026-12-11 07:52:14.074901+07');
INSERT INTO barbershop.appointment_service VALUES (21, 21, 3, 1, 4, 60000.00, 'Gội đầu thư giãn', 'CONFIRMED', '2026-12-11 07:54:09.919697+07', '2026-12-11 07:54:09.919697+07');
INSERT INTO barbershop.appointment_service VALUES (22, 21, 6, 2, 4, 480000.00, 'Combo Uốn Nhuộm Thời Trang', 'CONFIRMED', '2026-12-11 07:54:09.919697+07', '2026-12-11 07:54:09.919697+07');
INSERT INTO barbershop.appointment_service VALUES (23, 22, 3, 1, 4, 60000.00, 'Gội đầu thư giãn', 'CONFIRMED', '2026-12-11 08:15:28.107509+07', '2026-12-11 08:15:28.107509+07');
INSERT INTO barbershop.appointment_service VALUES (24, 23, 4, 1, 4, 140000.00, 'Tạo kiểu Pompadour', 'CONFIRMED', '2026-12-11 08:39:12.293442+07', '2026-12-11 08:39:12.293442+07');
INSERT INTO barbershop.appointment_service VALUES (25, 24, 1, 1, 5, 150000.00, 'Cắt tóc nam cơ bản', 'CONFIRMED', '2026-12-11 09:27:07.843873+07', '2026-12-11 09:27:07.843873+07');
INSERT INTO barbershop.appointment_service VALUES (26, 24, 2, 2, 5, 210000.00, 'Cắt tóc Fade', 'CONFIRMED', '2026-12-11 09:27:07.843873+07', '2026-12-11 09:27:07.843873+07');
INSERT INTO barbershop.appointment_service VALUES (27, 24, 6, 3, 5, 480000.00, 'Combo Uốn Nhuộm Thời Trang', 'CONFIRMED', '2026-12-11 09:27:07.843873+07', '2026-12-11 09:27:07.843873+07');


--
-- Data for Name: article; Type: TABLE DATA; Schema: barbershop; Owner: -
--

INSERT INTO barbershop.article VALUES (1, 1, 'Chọn kiểu Fade phù hợp từng dáng khuôn mặt nam', 'chon-kieu-fade-phu-hop-tung-dang-khuon-mat', 'Phân biệt Low Fade, Mid Fade và High Skin Fade để tôn đường nét khuôn mặt tròn, vuông hay dài.', 'Fade là kỹ thuật cắt chuyển tầng mượt mà từ sát chân tóc lên đỉnh đầu.

1. Mặt tròn hoặc hơi đầy: Ưu tiên High Fade hoặc Mid Fade để tạo cảm giác khuôn mặt thon dài và sắc nét hơn.
2. Mặt vuông góc cạnh: Low Fade giữ lại độ dày vừa phải hai bên thái dương giúp tổng thể hài hòa.
3. Chăm sóc tại nhà: Sử dụng sáp matte clay lượng bằng hạt đậu và gội sạch bằng dầu gội dịu nhẹ sau 24 giờ.', '/img/work-skin-fade.jpg', 'PUBLISHED', '2026-12-06 01:57:17.140487+07', '2026-12-06 01:57:17.140487+07', '2026-12-06 01:57:17.140487+07');
INSERT INTO barbershop.article VALUES (2, 1, 'Bí quyết giữ nếp Pompadour chuẩn quý ông cả ngày dài', 'bi-quyet-giu-nep-pompadour-chuan-quy-ong', 'Hướng dẫn sấy tạo phồng chân tóc kết hợp pomade gốc nước cho mái tóc bóng mượt không bết dính.', 'Pompadour đòi hỏi độ phồng tự nhiên ở phần mái trước nhưng vẫn gọn gàng hai bên mai.

- Bước 1: Gội sạch và lau ẩm tóc khoảng 70%, xịt một lớp pre-styling bảo vệ nhiệt.
- Bước 2: Dùng lược tròn kết hợp máy sấy thổi ngược chân tóc từ trước ra sau.
- Bước 3: Xoa đều pomade gốc nước trong lòng bàn tay rồi vuốt định hình, khóa nếp bằng luồng gió mát.', '/img/work-pompadour.jpg', 'PUBLISHED', '2026-12-08 01:57:17.140487+07', '2026-12-08 01:57:17.140487+07', '2026-12-08 01:57:17.140487+07');
INSERT INTO barbershop.article VALUES (3, 1, 'Chăm sóc tóc uốn nhuộm luôn bóng khỏe không khô xơ', 'cham-soc-toc-uon-nhuom-khong-kho-xo', 'Quy tắc vàng trong 48 giờ đầu sau khi uốn hoặc nhuộm khói để giữ màu bền và lọn tóc vào nếp.', 'Sau quy trình xử lý hóa chất, biểu bì tóc cần thời gian ổn định cấu trúc.

1. Không gội đầu bằng nước quá nóng trong 48 giờ đầu sau nhuộm/uốn.
2. Bổ sung dầu xả dưỡng ẩm hoặc hấp phục hồi keratin định kỳ 2 tuần/lần.
3. Khi đi nắng nên đội mũ thoáng khí để hạn chế tia UV làm phai tông màu khói.', '/img/work-dye-fashion.jpg', 'PUBLISHED', '2026-12-10 01:57:17.140487+07', '2026-12-10 01:57:17.140487+07', '2026-12-10 01:57:17.140487+07');
INSERT INTO barbershop.article VALUES (4, 1, 'Textured Crop — Kiểu tóc tối giản cho ngày bận rộn (Bản nháp)', 'textured-crop-toi-gian-ban-nhap', 'Bài viết nháp để Admin kiểm thử thao tác chỉnh sửa và xuất bản trong mục Bài viết.', 'Nội dung bản nháp đang hoàn thiện hình ảnh trước khi xuất bản ra trang Cẩm nang tóc của khách hàng.', '/img/work-textured-crop.jpg', 'DRAFT', NULL, '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');


--
-- Data for Name: article_service; Type: TABLE DATA; Schema: barbershop; Owner: -
--

INSERT INTO barbershop.article_service VALUES (1, 2);
INSERT INTO barbershop.article_service VALUES (2, 4);
INSERT INTO barbershop.article_service VALUES (2, 5);
INSERT INTO barbershop.article_service VALUES (3, 6);
INSERT INTO barbershop.article_service VALUES (3, 3);
INSERT INTO barbershop.article_service VALUES (4, 1);


--
-- Data for Name: badge_rule; Type: TABLE DATA; Schema: barbershop; Owner: -
--

INSERT INTO barbershop.badge_rule VALUES (1, 'Thợ Triển Vọng', NULL, 1, 4.00, 1, 'ACTIVE', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07', 0.00);
INSERT INTO barbershop.badge_rule VALUES (2, 'Nghệ Nhân Tỉ Mỉ', NULL, 2, 4.50, 2, 'ACTIVE', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07', 0.00);
INSERT INTO barbershop.badge_rule VALUES (3, 'Bậc Thầy Kéo Vàng', NULL, 3, 4.70, 3, 'ACTIVE', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07', 0.00);


--
-- Data for Name: barber; Type: TABLE DATA; Schema: barbershop; Owner: -
--

INSERT INTO barbershop.barber VALUES (5, 1, 1, '/img/barber-minh.jpg', 'Master Stylist chuyên Pompadour cổ điển, uốn Premlock và nhuộm khói thời trang.', '2019-03-15', 'https://www.instagram.com/4m1w.thotesthai', 'ACTIVE', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.barber VALUES (7, 1, 2, '/img/barber-khang.jpg', 'Phong cách trẻ trung, tỉ mỉ trong từng đường kéo, chuyên cắt gọn công sở và gội massage.', '2023-06-01', 'https://www.instagram.com/4m1w.khangbarber', 'ACTIVE', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.barber VALUES (4, 1, 3, '/img/barber-hoang.jpg', 'Chuyên Fade sắc nét, Textured Crop và tư vấn form đầu nam Á Đông với hơn 5 năm kinh nghiệm.', '2020-01-01', 'https://www.instagram.com/4m1w.hoangminhkhoi', 'ACTIVE', '2026-12-10 19:38:17.347482+07', '2026-12-11 06:10:52.746497+07');
INSERT INTO barbershop.barber VALUES (8, 2, 1, '/img/barber-tuan.jpg', 'Trưởng chi nhánh Quận 1 — 8 năm kinh nghiệm tạo kiểu quý ông, cạo râu chuẩn cổ điển.', NULL, 'https://www.instagram.com/4m1w.tuanbarber', 'ACTIVE', '2026-12-11 01:57:17.140487+07', '2026-12-14 08:13:23.545888+07');


--
-- Data for Name: barber_commission; Type: TABLE DATA; Schema: barbershop; Owner: -
--



--
-- Data for Name: barber_commission_payout; Type: TABLE DATA; Schema: barbershop; Owner: -
--



--
-- Data for Name: barber_leave; Type: TABLE DATA; Schema: barbershop; Owner: -
--

INSERT INTO barbershop.barber_leave VALUES (1, 4, '2026-12-22 13:00:00+07', '2026-12-22 18:00:00+07', 'Khám sức khỏe định kỳ buổi chiều', 'PENDING', NULL, NULL, NULL, '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.barber_leave VALUES (2, 7, '2026-12-19 08:00:00+07', '2026-12-19 12:00:00+07', 'Việc gia đình buổi sáng', 'APPROVED', 1, '2026-12-10 01:57:17.140487+07', 'Đã duyệt, các thợ khác hỗ trợ ca sáng.', '2026-12-10 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.barber_leave VALUES (3, 5, '2026-12-17 09:00:00+07', '2026-12-17 17:00:00+07', 'Xin nghỉ cuối tuần', 'REJECTED', 1, '2026-12-09 01:57:17.140487+07', 'Cuối tuần lượng khách cao, vui lòng đổi sang giữa tuần.', '2026-12-09 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');


--
-- Data for Name: barber_level; Type: TABLE DATA; Schema: barbershop; Owner: -
--

INSERT INTO barbershop.barber_level VALUES (1, 'Master', 'Cấp bậc chuyên gia', 3, 'ACTIVE', '2026-12-10 19:36:38.37051+07', '2026-12-10 19:36:38.37051+07', 0.00);
INSERT INTO barbershop.barber_level VALUES (2, 'Standard', 'Cấp bậc cơ bản', 1, 'ACTIVE', '2026-12-10 19:36:38.37051+07', '2026-12-10 19:36:38.37051+07', 0.00);
INSERT INTO barbershop.barber_level VALUES (3, 'Senior', 'Cấp bậc nâng cao', 2, 'ACTIVE', '2026-12-10 19:36:38.37051+07', '2026-12-10 19:36:38.37051+07', 0.00);


--
-- Data for Name: barber_pay_rate; Type: TABLE DATA; Schema: barbershop; Owner: -
--



--
-- Data for Name: barber_portfolio; Type: TABLE DATA; Schema: barbershop; Owner: -
--

INSERT INTO barbershop.barber_portfolio VALUES (4, 5, 'Classic Pompadour Lịch Lãm', '/img/work-pompadour.jpg', 'Phồng mái chuẩn form doanh nhân, giữ nếp cả ngày.', 0, 'PUBLISHED', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.barber_portfolio VALUES (5, 5, 'Nhuộm Khói Bạc Thời Thượng', '/img/work-dye-silver.jpg', 'Nâng nền an toàn kèm hấp phục hồi keratin.', 1, 'PUBLISHED', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.barber_portfolio VALUES (6, 5, 'Uốn Premlock Cá Tính (Chờ duyệt)', '/img/work-dye-fashion.jpg', 'Kiểu tóc mới hoàn thành chờ Admin kiểm duyệt.', 2, 'DRAFT', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.barber_portfolio VALUES (7, 7, 'Side Part Công Sở Gọn Gàng', '/img/work-textured-crop.jpg', 'Phù hợp môi trường văn phòng.', 0, 'PUBLISHED', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.barber_portfolio VALUES (8, 8, 'Cạo Râu Khăn Nóng & Fade Quý Ông', '/img/work-beard-shave.jpg', 'Trải nghiệm chăm sóc toàn diện tại chi nhánh Quận 1.', 0, 'PUBLISHED', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.barber_portfolio VALUES (1, 4, 'Mid Skin Fade & Textured Crop', '/img/work-skin-fade.jpg', 'Độ chuyển mượt từ 0mm kết hợp mái tỉa layer tự nhiên.', 1, 'PUBLISHED', '2026-12-11 01:57:17.140487+07', '2026-12-11 07:52:08.575859+07');
INSERT INTO barbershop.barber_portfolio VALUES (2, 4, 'Textured Crop Mùa Hè', '/img/work-textured-crop.jpg', 'Gọn gàng, dễ vuốt sáp trong 2 phút mỗi sáng.', 0, 'PUBLISHED', '2026-12-11 01:57:17.140487+07', '2026-12-11 07:52:08.575859+07');
INSERT INTO barbershop.barber_portfolio VALUES (3, 4, 'Taper Fade Cổ Điển (Chờ duyệt)', '/img/work-beard-trim.jpg', 'Mẫu tác phẩm mới chụp tuần này, chờ Admin công bố.', 2, 'DRAFT', '2026-12-11 01:57:17.140487+07', '2026-12-11 07:52:08.575859+07');


--
-- Data for Name: barber_schedule; Type: TABLE DATA; Schema: barbershop; Owner: -
--

INSERT INTO barbershop.barber_schedule VALUES (1, 4, NULL, 1, NULL, '2026-12-14 09:00:00+07', '2026-12-14 17:00:00+07', 'WORKING', 'CANCELLED', NULL, '2026-12-10 19:39:16.081656+07', '2026-12-11 01:24:43.165089+07');
INSERT INTO barbershop.barber_schedule VALUES (4, 4, NULL, 2, NULL, '2026-12-14 01:25:00+07', '2026-12-14 17:00:00+07', 'WORKING', 'CANCELLED', NULL, '2026-12-11 01:24:43.595234+07', '2026-12-11 01:38:00.422989+07');
INSERT INTO barbershop.barber_schedule VALUES (6, 4, NULL, 3, NULL, '2026-12-14 09:00:00+07', '2026-12-14 17:00:00+07', 'WORKING', 'CANCELLED', NULL, '2026-12-11 01:38:00.773515+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.barber_schedule VALUES (8, 4, NULL, 20, NULL, '2026-12-09 08:00:00+07', '2026-12-09 20:00:00+07', 'WORKING', 'ACTIVE', NULL, '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.barber_schedule VALUES (9, 4, NULL, 21, NULL, '2026-12-09 12:30:00+07', '2026-12-09 13:30:00+07', 'BREAK', 'ACTIVE', 'Nghỉ trưa theo ca', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.barber_schedule VALUES (10, 5, NULL, 22, NULL, '2026-12-09 08:00:00+07', '2026-12-09 20:00:00+07', 'WORKING', 'ACTIVE', NULL, '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.barber_schedule VALUES (11, 5, NULL, 23, NULL, '2026-12-09 12:00:00+07', '2026-12-09 13:00:00+07', 'BREAK', 'ACTIVE', 'Nghỉ trưa theo ca', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.barber_schedule VALUES (12, 7, NULL, 24, NULL, '2026-12-09 08:00:00+07', '2026-12-09 20:00:00+07', 'WORKING', 'ACTIVE', NULL, '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.barber_schedule VALUES (13, 7, NULL, 25, NULL, '2026-12-09 13:00:00+07', '2026-12-09 14:00:00+07', 'BREAK', 'ACTIVE', 'Nghỉ trưa theo ca', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.barber_schedule VALUES (14, 8, NULL, 26, NULL, '2026-12-09 08:00:00+07', '2026-12-09 20:00:00+07', 'WORKING', 'ACTIVE', NULL, '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.barber_schedule VALUES (15, 8, NULL, 27, NULL, '2026-12-09 12:30:00+07', '2026-12-09 13:30:00+07', 'BREAK', 'ACTIVE', 'Nghỉ trưa theo ca', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.barber_schedule VALUES (16, 4, NULL, 28, NULL, '2026-12-10 08:00:00+07', '2026-12-10 20:00:00+07', 'WORKING', 'ACTIVE', NULL, '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.barber_schedule VALUES (17, 4, NULL, 29, NULL, '2026-12-10 12:30:00+07', '2026-12-10 13:30:00+07', 'BREAK', 'ACTIVE', 'Nghỉ trưa theo ca', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.barber_schedule VALUES (18, 5, NULL, 30, NULL, '2026-12-10 08:00:00+07', '2026-12-10 20:00:00+07', 'WORKING', 'ACTIVE', NULL, '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.barber_schedule VALUES (19, 5, NULL, 31, NULL, '2026-12-10 12:00:00+07', '2026-12-10 13:00:00+07', 'BREAK', 'ACTIVE', 'Nghỉ trưa theo ca', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.barber_schedule VALUES (20, 7, NULL, 32, NULL, '2026-12-10 08:00:00+07', '2026-12-10 20:00:00+07', 'WORKING', 'ACTIVE', NULL, '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.barber_schedule VALUES (21, 7, NULL, 33, NULL, '2026-12-10 13:00:00+07', '2026-12-10 14:00:00+07', 'BREAK', 'ACTIVE', 'Nghỉ trưa theo ca', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.barber_schedule VALUES (22, 8, NULL, 34, NULL, '2026-12-10 08:00:00+07', '2026-12-10 20:00:00+07', 'WORKING', 'ACTIVE', NULL, '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.barber_schedule VALUES (23, 8, NULL, 35, NULL, '2026-12-10 12:30:00+07', '2026-12-10 13:30:00+07', 'BREAK', 'ACTIVE', 'Nghỉ trưa theo ca', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.barber_schedule VALUES (24, 4, NULL, 36, NULL, '2026-12-11 08:00:00+07', '2026-12-11 20:00:00+07', 'WORKING', 'ACTIVE', NULL, '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.barber_schedule VALUES (25, 4, NULL, 37, NULL, '2026-12-11 12:30:00+07', '2026-12-11 13:30:00+07', 'BREAK', 'ACTIVE', 'Nghỉ trưa theo ca', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.barber_schedule VALUES (26, 5, NULL, 38, NULL, '2026-12-11 08:00:00+07', '2026-12-11 20:00:00+07', 'WORKING', 'ACTIVE', NULL, '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.barber_schedule VALUES (27, 5, NULL, 39, NULL, '2026-12-11 12:00:00+07', '2026-12-11 13:00:00+07', 'BREAK', 'ACTIVE', 'Nghỉ trưa theo ca', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.barber_schedule VALUES (28, 7, NULL, 40, NULL, '2026-12-11 08:00:00+07', '2026-12-11 20:00:00+07', 'WORKING', 'ACTIVE', NULL, '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.barber_schedule VALUES (29, 7, NULL, 41, NULL, '2026-12-11 13:00:00+07', '2026-12-11 14:00:00+07', 'BREAK', 'ACTIVE', 'Nghỉ trưa theo ca', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.barber_schedule VALUES (30, 8, NULL, 42, NULL, '2026-12-11 08:00:00+07', '2026-12-11 20:00:00+07', 'WORKING', 'ACTIVE', NULL, '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.barber_schedule VALUES (31, 8, NULL, 43, NULL, '2026-12-11 12:30:00+07', '2026-12-11 13:30:00+07', 'BREAK', 'ACTIVE', 'Nghỉ trưa theo ca', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.barber_schedule VALUES (32, 4, NULL, 44, NULL, '2026-12-12 08:00:00+07', '2026-12-12 20:00:00+07', 'WORKING', 'ACTIVE', NULL, '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.barber_schedule VALUES (33, 4, NULL, 45, NULL, '2026-12-12 12:30:00+07', '2026-12-12 13:30:00+07', 'BREAK', 'ACTIVE', 'Nghỉ trưa theo ca', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.barber_schedule VALUES (34, 5, NULL, 46, NULL, '2026-12-12 08:00:00+07', '2026-12-12 20:00:00+07', 'WORKING', 'ACTIVE', NULL, '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.barber_schedule VALUES (35, 5, NULL, 47, NULL, '2026-12-12 12:00:00+07', '2026-12-12 13:00:00+07', 'BREAK', 'ACTIVE', 'Nghỉ trưa theo ca', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.barber_schedule VALUES (36, 7, NULL, 48, NULL, '2026-12-12 08:00:00+07', '2026-12-12 20:00:00+07', 'WORKING', 'ACTIVE', NULL, '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.barber_schedule VALUES (37, 7, NULL, 49, NULL, '2026-12-12 13:00:00+07', '2026-12-12 14:00:00+07', 'BREAK', 'ACTIVE', 'Nghỉ trưa theo ca', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.barber_schedule VALUES (38, 8, NULL, 50, NULL, '2026-12-12 08:00:00+07', '2026-12-12 20:00:00+07', 'WORKING', 'ACTIVE', NULL, '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.barber_schedule VALUES (39, 8, NULL, 51, NULL, '2026-12-12 12:30:00+07', '2026-12-12 13:30:00+07', 'BREAK', 'ACTIVE', 'Nghỉ trưa theo ca', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.barber_schedule VALUES (40, 4, NULL, 52, NULL, '2026-12-13 08:00:00+07', '2026-12-13 20:00:00+07', 'WORKING', 'ACTIVE', NULL, '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.barber_schedule VALUES (41, 4, NULL, 53, NULL, '2026-12-13 12:30:00+07', '2026-12-13 13:30:00+07', 'BREAK', 'ACTIVE', 'Nghỉ trưa theo ca', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.barber_schedule VALUES (42, 5, NULL, 54, NULL, '2026-12-13 08:00:00+07', '2026-12-13 20:00:00+07', 'WORKING', 'ACTIVE', NULL, '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.barber_schedule VALUES (43, 5, NULL, 55, NULL, '2026-12-13 12:00:00+07', '2026-12-13 13:00:00+07', 'BREAK', 'ACTIVE', 'Nghỉ trưa theo ca', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.barber_schedule VALUES (44, 7, NULL, 56, NULL, '2026-12-13 08:00:00+07', '2026-12-13 20:00:00+07', 'WORKING', 'ACTIVE', NULL, '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.barber_schedule VALUES (45, 7, NULL, 57, NULL, '2026-12-13 13:00:00+07', '2026-12-13 14:00:00+07', 'BREAK', 'ACTIVE', 'Nghỉ trưa theo ca', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.barber_schedule VALUES (46, 8, NULL, 58, NULL, '2026-12-13 08:00:00+07', '2026-12-13 20:00:00+07', 'WORKING', 'ACTIVE', NULL, '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.barber_schedule VALUES (47, 8, NULL, 59, NULL, '2026-12-13 12:30:00+07', '2026-12-13 13:30:00+07', 'BREAK', 'ACTIVE', 'Nghỉ trưa theo ca', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.barber_schedule VALUES (48, 4, NULL, 4, NULL, '2026-12-14 08:00:00+07', '2026-12-14 20:00:00+07', 'WORKING', 'ACTIVE', NULL, '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.barber_schedule VALUES (49, 4, NULL, 5, NULL, '2026-12-14 12:30:00+07', '2026-12-14 13:30:00+07', 'BREAK', 'ACTIVE', 'Nghỉ trưa theo ca', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.barber_schedule VALUES (50, 5, NULL, 6, NULL, '2026-12-14 08:00:00+07', '2026-12-14 20:00:00+07', 'WORKING', 'ACTIVE', NULL, '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.barber_schedule VALUES (51, 5, NULL, 7, NULL, '2026-12-14 12:00:00+07', '2026-12-14 13:00:00+07', 'BREAK', 'ACTIVE', 'Nghỉ trưa theo ca', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.barber_schedule VALUES (52, 7, NULL, 8, NULL, '2026-12-14 08:00:00+07', '2026-12-14 20:00:00+07', 'WORKING', 'ACTIVE', NULL, '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.barber_schedule VALUES (53, 7, NULL, 9, NULL, '2026-12-14 13:00:00+07', '2026-12-14 14:00:00+07', 'BREAK', 'ACTIVE', 'Nghỉ trưa theo ca', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.barber_schedule VALUES (54, 8, NULL, 10, NULL, '2026-12-14 08:00:00+07', '2026-12-14 20:00:00+07', 'WORKING', 'ACTIVE', NULL, '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.barber_schedule VALUES (55, 8, NULL, 11, NULL, '2026-12-14 12:30:00+07', '2026-12-14 13:30:00+07', 'BREAK', 'ACTIVE', 'Nghỉ trưa theo ca', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.barber_schedule VALUES (56, 4, NULL, 12, NULL, '2026-12-15 08:00:00+07', '2026-12-15 20:00:00+07', 'WORKING', 'ACTIVE', NULL, '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.barber_schedule VALUES (57, 4, NULL, 13, NULL, '2026-12-15 12:30:00+07', '2026-12-15 13:30:00+07', 'BREAK', 'ACTIVE', 'Nghỉ trưa theo ca', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.barber_schedule VALUES (58, 5, NULL, 14, NULL, '2026-12-15 08:00:00+07', '2026-12-15 20:00:00+07', 'WORKING', 'ACTIVE', NULL, '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.barber_schedule VALUES (59, 5, NULL, 15, NULL, '2026-12-15 12:00:00+07', '2026-12-15 13:00:00+07', 'BREAK', 'ACTIVE', 'Nghỉ trưa theo ca', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.barber_schedule VALUES (60, 7, NULL, 16, NULL, '2026-12-15 08:00:00+07', '2026-12-15 20:00:00+07', 'WORKING', 'ACTIVE', NULL, '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.barber_schedule VALUES (61, 7, NULL, 17, NULL, '2026-12-15 13:00:00+07', '2026-12-15 14:00:00+07', 'BREAK', 'ACTIVE', 'Nghỉ trưa theo ca', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.barber_schedule VALUES (62, 8, NULL, 18, NULL, '2026-12-15 08:00:00+07', '2026-12-15 20:00:00+07', 'WORKING', 'ACTIVE', NULL, '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.barber_schedule VALUES (63, 8, NULL, 19, NULL, '2026-12-15 12:30:00+07', '2026-12-15 13:30:00+07', 'BREAK', 'ACTIVE', 'Nghỉ trưa theo ca', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.barber_schedule VALUES (64, 4, NULL, 20, NULL, '2026-12-16 08:00:00+07', '2026-12-16 20:00:00+07', 'WORKING', 'ACTIVE', NULL, '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.barber_schedule VALUES (65, 4, NULL, 21, NULL, '2026-12-16 12:30:00+07', '2026-12-16 13:30:00+07', 'BREAK', 'ACTIVE', 'Nghỉ trưa theo ca', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.barber_schedule VALUES (66, 5, NULL, 22, NULL, '2026-12-16 08:00:00+07', '2026-12-16 20:00:00+07', 'WORKING', 'ACTIVE', NULL, '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.barber_schedule VALUES (67, 5, NULL, 23, NULL, '2026-12-16 12:00:00+07', '2026-12-16 13:00:00+07', 'BREAK', 'ACTIVE', 'Nghỉ trưa theo ca', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.barber_schedule VALUES (68, 7, NULL, 24, NULL, '2026-12-16 08:00:00+07', '2026-12-16 20:00:00+07', 'WORKING', 'ACTIVE', NULL, '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.barber_schedule VALUES (69, 7, NULL, 25, NULL, '2026-12-16 13:00:00+07', '2026-12-16 14:00:00+07', 'BREAK', 'ACTIVE', 'Nghỉ trưa theo ca', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.barber_schedule VALUES (70, 8, NULL, 26, NULL, '2026-12-16 08:00:00+07', '2026-12-16 20:00:00+07', 'WORKING', 'ACTIVE', NULL, '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.barber_schedule VALUES (71, 8, NULL, 27, NULL, '2026-12-16 12:30:00+07', '2026-12-16 13:30:00+07', 'BREAK', 'ACTIVE', 'Nghỉ trưa theo ca', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.barber_schedule VALUES (72, 4, NULL, 28, NULL, '2026-12-17 08:00:00+07', '2026-12-17 20:00:00+07', 'WORKING', 'ACTIVE', NULL, '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.barber_schedule VALUES (73, 4, NULL, 29, NULL, '2026-12-17 12:30:00+07', '2026-12-17 13:30:00+07', 'BREAK', 'ACTIVE', 'Nghỉ trưa theo ca', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.barber_schedule VALUES (74, 5, NULL, 30, NULL, '2026-12-17 08:00:00+07', '2026-12-17 20:00:00+07', 'WORKING', 'ACTIVE', NULL, '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.barber_schedule VALUES (75, 5, NULL, 31, NULL, '2026-12-17 12:00:00+07', '2026-12-17 13:00:00+07', 'BREAK', 'ACTIVE', 'Nghỉ trưa theo ca', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.barber_schedule VALUES (76, 7, NULL, 32, NULL, '2026-12-17 08:00:00+07', '2026-12-17 20:00:00+07', 'WORKING', 'ACTIVE', NULL, '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.barber_schedule VALUES (77, 7, NULL, 33, NULL, '2026-12-17 13:00:00+07', '2026-12-17 14:00:00+07', 'BREAK', 'ACTIVE', 'Nghỉ trưa theo ca', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.barber_schedule VALUES (78, 8, NULL, 34, NULL, '2026-12-17 08:00:00+07', '2026-12-17 20:00:00+07', 'WORKING', 'ACTIVE', NULL, '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.barber_schedule VALUES (79, 8, NULL, 35, NULL, '2026-12-17 12:30:00+07', '2026-12-17 13:30:00+07', 'BREAK', 'ACTIVE', 'Nghỉ trưa theo ca', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.barber_schedule VALUES (80, 4, NULL, 36, NULL, '2026-12-18 08:00:00+07', '2026-12-18 20:00:00+07', 'WORKING', 'ACTIVE', NULL, '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.barber_schedule VALUES (81, 4, NULL, 37, NULL, '2026-12-18 12:30:00+07', '2026-12-18 13:30:00+07', 'BREAK', 'ACTIVE', 'Nghỉ trưa theo ca', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.barber_schedule VALUES (82, 5, NULL, 38, NULL, '2026-12-18 08:00:00+07', '2026-12-18 20:00:00+07', 'WORKING', 'ACTIVE', NULL, '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.barber_schedule VALUES (83, 5, NULL, 39, NULL, '2026-12-18 12:00:00+07', '2026-12-18 13:00:00+07', 'BREAK', 'ACTIVE', 'Nghỉ trưa theo ca', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.barber_schedule VALUES (84, 7, NULL, 40, NULL, '2026-12-18 08:00:00+07', '2026-12-18 20:00:00+07', 'WORKING', 'ACTIVE', NULL, '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.barber_schedule VALUES (85, 7, NULL, 41, NULL, '2026-12-18 13:00:00+07', '2026-12-18 14:00:00+07', 'BREAK', 'ACTIVE', 'Nghỉ trưa theo ca', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.barber_schedule VALUES (86, 8, NULL, 42, NULL, '2026-12-18 08:00:00+07', '2026-12-18 20:00:00+07', 'WORKING', 'ACTIVE', NULL, '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.barber_schedule VALUES (87, 8, NULL, 43, NULL, '2026-12-18 12:30:00+07', '2026-12-18 13:30:00+07', 'BREAK', 'ACTIVE', 'Nghỉ trưa theo ca', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.barber_schedule VALUES (88, 7, NULL, NULL, NULL, '2026-12-15 17:00:00+07', '2026-12-15 18:00:00+07', 'PERSONAL', 'ACTIVE', 'Đào tạo kỹ thuật Fade mới nội bộ', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.barber_schedule VALUES (89, 7, NULL, NULL, 2, '2026-12-19 08:00:00+07', '2026-12-19 12:00:00+07', 'LEAVE', 'ACTIVE', 'Nghỉ phép đã duyệt', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.barber_schedule VALUES (90, 4, 5, NULL, NULL, '2026-12-06 10:00:00+07', '2026-12-06 10:30:00+07', 'BOOKING', 'ACTIVE', NULL, '2026-12-05 01:57:17.140487+07', '2026-12-06 10:30:00+07');
INSERT INTO barbershop.barber_schedule VALUES (91, 4, 6, NULL, NULL, '2026-12-08 14:00:00+07', '2026-12-08 14:45:00+07', 'BOOKING', 'ACTIVE', NULL, '2026-12-07 01:57:17.140487+07', '2026-12-08 14:45:00+07');
INSERT INTO barbershop.barber_schedule VALUES (92, 4, 7, NULL, NULL, '2026-12-09 10:00:00+07', '2026-12-09 10:30:00+07', 'BOOKING', 'ACTIVE', NULL, '2026-12-08 01:57:17.140487+07', '2026-12-09 10:30:00+07');
INSERT INTO barbershop.barber_schedule VALUES (93, 5, 8, NULL, NULL, '2026-12-09 10:30:00+07', '2026-12-09 11:15:00+07', 'BOOKING', 'ACTIVE', NULL, '2026-12-08 01:57:17.140487+07', '2026-12-09 11:15:00+07');
INSERT INTO barbershop.barber_schedule VALUES (94, 5, 9, NULL, NULL, '2026-12-10 16:00:00+07', '2026-12-10 16:45:00+07', 'BOOKING', 'ACTIVE', NULL, '2026-12-09 01:57:17.140487+07', '2026-12-10 16:45:00+07');
INSERT INTO barbershop.barber_schedule VALUES (95, 7, 10, NULL, NULL, '2026-12-10 11:00:00+07', '2026-12-10 11:45:00+07', 'BOOKING', 'ACTIVE', NULL, '2026-12-09 01:57:17.140487+07', '2026-12-10 11:45:00+07');
INSERT INTO barbershop.barber_schedule VALUES (96, 4, 11, NULL, NULL, '2026-12-11 09:00:00+07', '2026-12-11 09:30:00+07', 'BOOKING', 'ACTIVE', NULL, '2026-12-10 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.barber_schedule VALUES (97, 5, 12, NULL, NULL, '2026-12-11 00:30:00+07', '2026-12-11 01:00:00+07', 'BOOKING', 'ACTIVE', NULL, '2026-12-10 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.barber_schedule VALUES (98, 4, 13, NULL, NULL, '2026-12-11 15:00:00+07', '2026-12-11 15:45:00+07', 'BOOKING', 'ACTIVE', NULL, '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.barber_schedule VALUES (99, 7, 14, NULL, NULL, '2026-12-12 15:00:00+07', '2026-12-12 15:30:00+07', 'BOOKING', 'ACTIVE', NULL, '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.barber_schedule VALUES (100, 5, 15, NULL, NULL, '2026-12-12 15:30:00+07', '2026-12-12 16:15:00+07', 'BOOKING', 'ACTIVE', NULL, '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.barber_schedule VALUES (101, 7, 16, NULL, NULL, '2026-12-12 11:00:00+07', '2026-12-12 11:30:00+07', 'BOOKING', 'CANCELLED', NULL, '2026-12-10 01:57:17.140487+07', '2026-12-10 19:57:17.140487+07');
INSERT INTO barbershop.barber_schedule VALUES (102, 8, 17, NULL, NULL, '2026-12-12 09:30:00+07', '2026-12-12 10:15:00+07', 'BOOKING', 'ACTIVE', NULL, '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.barber_schedule VALUES (103, 4, NULL, 44, NULL, '2026-12-19 08:00:00+07', '2026-12-19 20:00:00+07', 'WORKING', 'ACTIVE', NULL, '2026-12-11 01:59:38.500972+07', '2026-12-11 01:59:38.500972+07');
INSERT INTO barbershop.barber_schedule VALUES (104, 4, NULL, 45, NULL, '2026-12-19 12:30:00+07', '2026-12-19 13:30:00+07', 'BREAK', 'ACTIVE', NULL, '2026-12-11 01:59:38.736128+07', '2026-12-11 01:59:38.736128+07');
INSERT INTO barbershop.barber_schedule VALUES (105, 4, NULL, 52, NULL, '2026-12-20 08:00:00+07', '2026-12-20 20:00:00+07', 'WORKING', 'ACTIVE', NULL, '2026-12-11 01:59:38.928008+07', '2026-12-11 01:59:38.928008+07');
INSERT INTO barbershop.barber_schedule VALUES (106, 4, NULL, 53, NULL, '2026-12-20 12:30:00+07', '2026-12-20 13:30:00+07', 'BREAK', 'ACTIVE', NULL, '2026-12-11 01:59:39.116585+07', '2026-12-11 01:59:39.116585+07');
INSERT INTO barbershop.barber_schedule VALUES (113, 5, 24, NULL, NULL, '2026-12-11 10:00:00+07', '2026-12-11 10:30:00+07', 'BOOKING', 'CANCELLED', NULL, '2026-12-11 07:36:52.728464+07', '2026-12-11 07:52:14.074901+07');
INSERT INTO barbershop.barber_schedule VALUES (114, 5, 25, NULL, NULL, '2026-12-11 10:30:00+07', '2026-12-11 11:15:00+07', 'BOOKING', 'CANCELLED', NULL, '2026-12-11 07:36:54.688636+07', '2026-12-11 07:52:14.074901+07');
INSERT INTO barbershop.barber_schedule VALUES (115, 4, 26, NULL, NULL, '2026-12-11 09:30:00+07', '2026-12-11 10:00:00+07', 'BOOKING', 'ACTIVE', NULL, '2026-12-11 07:54:14.200018+07', '2026-12-11 07:54:14.200018+07');
INSERT INTO barbershop.barber_schedule VALUES (116, 4, 27, NULL, NULL, '2026-12-11 10:00:00+07', '2026-12-11 10:30:00+07', 'BOOKING', 'ACTIVE', NULL, '2026-12-11 07:54:16.232147+07', '2026-12-11 07:54:16.232147+07');
INSERT INTO barbershop.barber_schedule VALUES (117, 4, 28, NULL, NULL, '2026-12-11 10:30:00+07', '2026-12-11 11:00:00+07', 'BOOKING', 'ACTIVE', NULL, '2026-12-11 07:54:17.971478+07', '2026-12-11 07:54:17.971478+07');
INSERT INTO barbershop.barber_schedule VALUES (118, 4, 29, NULL, NULL, '2026-12-11 11:00:00+07', '2026-12-11 11:30:00+07', 'BOOKING', 'ACTIVE', NULL, '2026-12-11 07:54:19.941927+07', '2026-12-11 07:54:19.941927+07');
INSERT INTO barbershop.barber_schedule VALUES (119, 4, 30, NULL, NULL, '2026-12-11 17:00:00+07', '2026-12-11 17:30:00+07', 'BOOKING', 'ACTIVE', NULL, '2026-12-11 08:15:31.896911+07', '2026-12-11 08:15:31.896911+07');
INSERT INTO barbershop.barber_schedule VALUES (120, 4, 31, NULL, NULL, '2026-12-11 17:30:00+07', '2026-12-11 18:00:00+07', 'BOOKING', 'ACTIVE', NULL, '2026-12-11 08:39:16.988937+07', '2026-12-11 08:39:16.988937+07');
INSERT INTO barbershop.barber_schedule VALUES (121, 5, 32, NULL, NULL, '2026-12-11 13:00:00+07', '2026-12-11 13:30:00+07', 'BOOKING', 'ACTIVE', NULL, '2026-12-11 09:27:12.551483+07', '2026-12-11 09:27:12.551483+07');
INSERT INTO barbershop.barber_schedule VALUES (122, 5, 33, NULL, NULL, '2026-12-11 13:30:00+07', '2026-12-11 14:15:00+07', 'BOOKING', 'ACTIVE', NULL, '2026-12-11 09:27:14.618024+07', '2026-12-11 09:27:14.618024+07');
INSERT INTO barbershop.barber_schedule VALUES (123, 5, 34, NULL, NULL, '2026-12-11 14:15:00+07', '2026-12-11 14:45:00+07', 'BOOKING', 'ACTIVE', NULL, '2026-12-11 09:27:16.522067+07', '2026-12-11 09:27:16.522067+07');
INSERT INTO barbershop.barber_schedule VALUES (124, 5, 35, NULL, NULL, '2026-12-11 14:45:00+07', '2026-12-11 15:15:00+07', 'BOOKING', 'ACTIVE', NULL, '2026-12-11 09:27:18.24057+07', '2026-12-11 09:27:18.24057+07');
INSERT INTO barbershop.barber_schedule VALUES (125, 5, 36, NULL, NULL, '2026-12-11 15:15:00+07', '2026-12-11 15:45:00+07', 'BOOKING', 'ACTIVE', NULL, '2026-12-11 09:27:19.938411+07', '2026-12-11 09:27:19.938411+07');
INSERT INTO barbershop.barber_schedule VALUES (126, 4, NULL, 4, NULL, '2026-12-21 08:00:00+07', '2026-12-21 20:00:00+07', 'WORKING', 'ACTIVE', NULL, '2026-12-14 08:43:02.139472+07', '2026-12-14 08:43:02.139472+07');
INSERT INTO barbershop.barber_schedule VALUES (127, 4, NULL, 5, NULL, '2026-12-21 12:30:00+07', '2026-12-21 13:30:00+07', 'BREAK', 'ACTIVE', NULL, '2026-12-14 08:43:02.38314+07', '2026-12-14 08:43:02.38314+07');
INSERT INTO barbershop.barber_schedule VALUES (128, 5, NULL, 46, NULL, '2026-12-19 08:00:00+07', '2026-12-19 20:00:00+07', 'WORKING', 'ACTIVE', NULL, '2026-12-14 08:43:12.29034+07', '2026-12-14 08:43:12.29034+07');
INSERT INTO barbershop.barber_schedule VALUES (129, 5, NULL, 47, NULL, '2026-12-19 12:00:00+07', '2026-12-19 13:00:00+07', 'BREAK', 'ACTIVE', NULL, '2026-12-14 08:43:12.480283+07', '2026-12-14 08:43:12.480283+07');
INSERT INTO barbershop.barber_schedule VALUES (130, 7, NULL, 48, NULL, '2026-12-19 08:00:00+07', '2026-12-19 20:00:00+07', 'WORKING', 'ACTIVE', NULL, '2026-12-14 08:43:12.85928+07', '2026-12-14 08:43:12.85928+07');
INSERT INTO barbershop.barber_schedule VALUES (131, 7, NULL, 49, NULL, '2026-12-19 13:00:00+07', '2026-12-19 14:00:00+07', 'BREAK', 'ACTIVE', NULL, '2026-12-14 08:43:13.059008+07', '2026-12-14 08:43:13.059008+07');
INSERT INTO barbershop.barber_schedule VALUES (132, 5, NULL, 54, NULL, '2026-12-20 08:00:00+07', '2026-12-20 20:00:00+07', 'WORKING', 'ACTIVE', NULL, '2026-12-14 08:43:14.22226+07', '2026-12-14 08:43:14.22226+07');
INSERT INTO barbershop.barber_schedule VALUES (133, 5, NULL, 55, NULL, '2026-12-20 12:00:00+07', '2026-12-20 13:00:00+07', 'BREAK', 'ACTIVE', NULL, '2026-12-14 08:43:14.419256+07', '2026-12-14 08:43:14.419256+07');
INSERT INTO barbershop.barber_schedule VALUES (134, 7, NULL, 56, NULL, '2026-12-20 08:00:00+07', '2026-12-20 20:00:00+07', 'WORKING', 'ACTIVE', NULL, '2026-12-14 08:43:14.813642+07', '2026-12-14 08:43:14.813642+07');
INSERT INTO barbershop.barber_schedule VALUES (135, 7, NULL, 57, NULL, '2026-12-20 13:00:00+07', '2026-12-20 14:00:00+07', 'BREAK', 'ACTIVE', NULL, '2026-12-14 08:43:15.004345+07', '2026-12-14 08:43:15.004345+07');
INSERT INTO barbershop.barber_schedule VALUES (136, 5, NULL, 6, NULL, '2026-12-21 08:00:00+07', '2026-12-21 20:00:00+07', 'WORKING', 'ACTIVE', NULL, '2026-12-14 08:43:16.170289+07', '2026-12-14 08:43:16.170289+07');
INSERT INTO barbershop.barber_schedule VALUES (137, 5, NULL, 7, NULL, '2026-12-21 12:00:00+07', '2026-12-21 13:00:00+07', 'BREAK', 'ACTIVE', NULL, '2026-12-14 08:43:16.37321+07', '2026-12-14 08:43:16.37321+07');
INSERT INTO barbershop.barber_schedule VALUES (138, 7, NULL, 8, NULL, '2026-12-21 08:00:00+07', '2026-12-21 20:00:00+07', 'WORKING', 'ACTIVE', NULL, '2026-12-14 08:43:16.771769+07', '2026-12-14 08:43:16.771769+07');
INSERT INTO barbershop.barber_schedule VALUES (139, 7, NULL, 9, NULL, '2026-12-21 13:00:00+07', '2026-12-21 14:00:00+07', 'BREAK', 'ACTIVE', NULL, '2026-12-14 08:43:16.971452+07', '2026-12-14 08:43:16.971452+07');
INSERT INTO barbershop.barber_schedule VALUES (140, 4, NULL, 12, NULL, '2026-12-22 08:00:00+07', '2026-12-22 20:00:00+07', 'WORKING', 'ACTIVE', NULL, '2026-12-16 07:45:54.043169+07', '2026-12-16 07:45:54.043169+07');
INSERT INTO barbershop.barber_schedule VALUES (141, 4, NULL, 13, NULL, '2026-12-22 12:30:00+07', '2026-12-22 13:30:00+07', 'BREAK', 'ACTIVE', NULL, '2026-12-16 07:45:54.082274+07', '2026-12-16 07:45:54.082274+07');
INSERT INTO barbershop.barber_schedule VALUES (142, 4, NULL, 20, NULL, '2026-12-23 08:00:00+07', '2026-12-23 20:00:00+07', 'WORKING', 'ACTIVE', NULL, '2026-12-16 07:45:54.084273+07', '2026-12-16 07:45:54.084273+07');
INSERT INTO barbershop.barber_schedule VALUES (143, 4, NULL, 21, NULL, '2026-12-23 12:30:00+07', '2026-12-23 13:30:00+07', 'BREAK', 'ACTIVE', NULL, '2026-12-16 07:45:54.086275+07', '2026-12-16 07:45:54.086275+07');


--
-- Data for Name: barber_service; Type: TABLE DATA; Schema: barbershop; Owner: -
--

INSERT INTO barbershop.barber_service VALUES (4, 1);
INSERT INTO barbershop.barber_service VALUES (4, 3);
INSERT INTO barbershop.barber_service VALUES (5, 1);
INSERT INTO barbershop.barber_service VALUES (7, 1);
INSERT INTO barbershop.barber_service VALUES (4, 2);
INSERT INTO barbershop.barber_service VALUES (5, 2);
INSERT INTO barbershop.barber_service VALUES (7, 2);
INSERT INTO barbershop.barber_service VALUES (5, 3);
INSERT INTO barbershop.barber_service VALUES (7, 3);
INSERT INTO barbershop.barber_service VALUES (4, 4);
INSERT INTO barbershop.barber_service VALUES (5, 4);
INSERT INTO barbershop.barber_service VALUES (7, 4);
INSERT INTO barbershop.barber_service VALUES (4, 5);
INSERT INTO barbershop.barber_service VALUES (5, 5);
INSERT INTO barbershop.barber_service VALUES (7, 5);
INSERT INTO barbershop.barber_service VALUES (4, 6);
INSERT INTO barbershop.barber_service VALUES (5, 6);
INSERT INTO barbershop.barber_service VALUES (7, 6);
INSERT INTO barbershop.barber_service VALUES (8, 7);


--
-- Data for Name: barber_specialty; Type: TABLE DATA; Schema: barbershop; Owner: -
--

INSERT INTO barbershop.barber_specialty VALUES (4, 1);
INSERT INTO barbershop.barber_specialty VALUES (4, 3);
INSERT INTO barbershop.barber_specialty VALUES (4, 2);
INSERT INTO barbershop.barber_specialty VALUES (5, 1);
INSERT INTO barbershop.barber_specialty VALUES (5, 3);
INSERT INTO barbershop.barber_specialty VALUES (5, 2);
INSERT INTO barbershop.barber_specialty VALUES (7, 1);
INSERT INTO barbershop.barber_specialty VALUES (7, 3);
INSERT INTO barbershop.barber_specialty VALUES (7, 2);
INSERT INTO barbershop.barber_specialty VALUES (8, 1);
INSERT INTO barbershop.barber_specialty VALUES (8, 3);
INSERT INTO barbershop.barber_specialty VALUES (8, 2);


--
-- Data for Name: booking_hold; Type: TABLE DATA; Schema: barbershop; Owner: -
--

INSERT INTO barbershop.booking_hold VALUES (1, 5, 50000.00, '2026-12-05 01:57:17.140487+07', '2026-12-05 02:12:17.140487+07', 'PAID', '2026-12-05 02:02:17.140487+07');
INSERT INTO barbershop.booking_hold VALUES (2, 8, 50000.00, '2026-12-09 01:57:17.140487+07', '2026-12-09 02:12:17.140487+07', 'PAID', '2026-12-09 02:02:17.140487+07');
INSERT INTO barbershop.booking_hold VALUES (3, 10, 50000.00, '2026-12-10 01:57:17.140487+07', '2026-12-10 02:12:17.140487+07', 'PAID', '2026-12-10 01:59:17.140487+07');
INSERT INTO barbershop.booking_hold VALUES (4, 11, 50000.00, '2026-12-10 01:57:17.140487+07', '2026-12-10 02:12:17.140487+07', 'PAID', '2026-12-10 02:00:17.140487+07');
INSERT INTO barbershop.booking_hold VALUES (5, 13, 50000.00, '2026-12-11 01:57:17.140487+07', '2026-12-18 01:57:17.140487+07', 'WAITING', NULL);
INSERT INTO barbershop.booking_hold VALUES (6, 20, 50000.00, '2026-12-11 07:36:55.066876+07', '2026-12-11 07:51:55.066876+07', 'EXPIRED', '2026-12-11 07:52:10.346951+07');


--
-- Data for Name: branch; Type: TABLE DATA; Schema: barbershop; Owner: -
--

INSERT INTO barbershop.branch VALUES (1, '4M1W Thủ Đức', '123 Võ Văn Ngân, Thủ Đức, TP. Hồ Chí Minh', '0900000099', 'contact@4m1w.example', 'Asia/Ho_Chi_Minh', 120, 'ACTIVE', '2026-12-10 19:36:38.37051+07', '2026-12-10 19:36:38.37051+07', NULL);
INSERT INTO barbershop.branch VALUES (2, '4M1W Quận 1', '88 Nguyễn Huệ, Bến Nghé, Quận 1, TP. Hồ Chí Minh', '0900000098', 'quan1@4m1w.local', 'Asia/Ho_Chi_Minh', 120, 'ACTIVE', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07', NULL);


--
-- Data for Name: branch_daily_roster; Type: TABLE DATA; Schema: barbershop; Owner: -
--

INSERT INTO barbershop.branch_daily_roster VALUES (1, 1, '2026-12-14', 4, 5);
INSERT INTO barbershop.branch_daily_roster VALUES (2, 1, '2026-12-15', 7, 4);
INSERT INTO barbershop.branch_daily_roster VALUES (3, 1, '2026-12-16', 5, 7);
INSERT INTO barbershop.branch_daily_roster VALUES (4, 1, '2026-12-17', 4, 5);
INSERT INTO barbershop.branch_daily_roster VALUES (5, 1, '2026-12-18', 7, 4);
INSERT INTO barbershop.branch_daily_roster VALUES (6, 1, '2026-12-19', 5, 7);
INSERT INTO barbershop.branch_daily_roster VALUES (7, 1, '2026-12-20', 4, 5);
INSERT INTO barbershop.branch_daily_roster VALUES (8, 1, '2026-12-21', 7, 4);


--
-- Data for Name: branch_opening_hour; Type: TABLE DATA; Schema: barbershop; Owner: -
--

INSERT INTO barbershop.branch_opening_hour VALUES (8, 1, 1, '01:24:00', '19:23:00', '2026-12-11', NULL, 'CANCELLED', '2026-12-11 01:23:50.868437+07');
INSERT INTO barbershop.branch_opening_hour VALUES (9, 1, 2, '01:24:00', '19:23:00', '2026-12-11', NULL, 'CANCELLED', '2026-12-11 01:23:50.868437+07');
INSERT INTO barbershop.branch_opening_hour VALUES (10, 1, 3, '01:24:00', '19:23:00', '2026-12-11', NULL, 'CANCELLED', '2026-12-11 01:23:50.868437+07');
INSERT INTO barbershop.branch_opening_hour VALUES (11, 1, 4, '01:24:00', '19:23:00', '2026-12-11', NULL, 'CANCELLED', '2026-12-11 01:23:50.868437+07');
INSERT INTO barbershop.branch_opening_hour VALUES (12, 1, 5, '01:24:00', '19:23:00', '2026-12-11', NULL, 'CANCELLED', '2026-12-11 01:23:50.868437+07');
INSERT INTO barbershop.branch_opening_hour VALUES (13, 1, 6, '01:24:00', '19:23:00', '2026-12-11', NULL, 'CANCELLED', '2026-12-11 01:23:50.868437+07');
INSERT INTO barbershop.branch_opening_hour VALUES (14, 1, 7, '01:24:00', '19:23:00', '2026-12-11', NULL, 'CANCELLED', '2026-12-11 01:23:50.868437+07');
INSERT INTO barbershop.branch_opening_hour VALUES (15, 1, 1, '01:26:00', '19:23:00', '2026-12-11', NULL, 'CANCELLED', '2026-12-11 01:24:04.9413+07');
INSERT INTO barbershop.branch_opening_hour VALUES (16, 1, 2, '01:26:00', '19:23:00', '2026-12-11', NULL, 'CANCELLED', '2026-12-11 01:24:04.9413+07');
INSERT INTO barbershop.branch_opening_hour VALUES (17, 1, 3, '01:26:00', '19:23:00', '2026-12-11', NULL, 'CANCELLED', '2026-12-11 01:24:04.9413+07');
INSERT INTO barbershop.branch_opening_hour VALUES (18, 1, 4, '01:26:00', '19:23:00', '2026-12-11', NULL, 'CANCELLED', '2026-12-11 01:24:04.9413+07');
INSERT INTO barbershop.branch_opening_hour VALUES (19, 1, 5, '01:26:00', '19:23:00', '2026-12-11', NULL, 'CANCELLED', '2026-12-11 01:24:04.9413+07');
INSERT INTO barbershop.branch_opening_hour VALUES (20, 1, 6, '01:26:00', '19:23:00', '2026-12-11', NULL, 'CANCELLED', '2026-12-11 01:24:04.9413+07');
INSERT INTO barbershop.branch_opening_hour VALUES (21, 1, 7, '01:26:00', '19:23:00', '2026-12-11', NULL, 'CANCELLED', '2026-12-11 01:24:04.9413+07');
INSERT INTO barbershop.branch_opening_hour VALUES (1, 1, 1, '08:00:00', '20:00:00', '2026-12-10', '2026-12-10', 'CANCELLED', '2026-12-10 19:36:38.37051+07');
INSERT INTO barbershop.branch_opening_hour VALUES (22, 1, 1, '01:25:00', '19:23:00', '2026-12-11', NULL, 'CANCELLED', '2026-12-11 01:24:18.575851+07');
INSERT INTO barbershop.branch_opening_hour VALUES (2, 1, 2, '08:00:00', '20:00:00', '2026-12-10', '2026-12-10', 'CANCELLED', '2026-12-10 19:36:38.37051+07');
INSERT INTO barbershop.branch_opening_hour VALUES (23, 1, 2, '01:25:00', '19:23:00', '2026-12-11', NULL, 'CANCELLED', '2026-12-11 01:24:18.575851+07');
INSERT INTO barbershop.branch_opening_hour VALUES (3, 1, 3, '08:00:00', '20:00:00', '2026-12-10', '2026-12-10', 'CANCELLED', '2026-12-10 19:36:38.37051+07');
INSERT INTO barbershop.branch_opening_hour VALUES (24, 1, 3, '01:25:00', '19:23:00', '2026-12-11', NULL, 'CANCELLED', '2026-12-11 01:24:18.575851+07');
INSERT INTO barbershop.branch_opening_hour VALUES (4, 1, 4, '08:00:00', '20:00:00', '2026-12-10', '2026-12-10', 'CANCELLED', '2026-12-10 19:36:38.37051+07');
INSERT INTO barbershop.branch_opening_hour VALUES (25, 1, 4, '01:25:00', '19:23:00', '2026-12-11', NULL, 'CANCELLED', '2026-12-11 01:24:18.575851+07');
INSERT INTO barbershop.branch_opening_hour VALUES (5, 1, 5, '08:00:00', '20:00:00', '2026-12-10', '2026-12-10', 'CANCELLED', '2026-12-10 19:36:38.37051+07');
INSERT INTO barbershop.branch_opening_hour VALUES (26, 1, 5, '01:25:00', '19:23:00', '2026-12-11', NULL, 'CANCELLED', '2026-12-11 01:24:18.575851+07');
INSERT INTO barbershop.branch_opening_hour VALUES (6, 1, 6, '08:00:00', '20:00:00', '2026-12-10', '2026-12-10', 'CANCELLED', '2026-12-10 19:36:38.37051+07');
INSERT INTO barbershop.branch_opening_hour VALUES (27, 1, 6, '01:25:00', '19:23:00', '2026-12-11', NULL, 'CANCELLED', '2026-12-11 01:24:18.575851+07');
INSERT INTO barbershop.branch_opening_hour VALUES (7, 1, 7, '08:00:00', '20:00:00', '2026-12-10', '2026-12-10', 'CANCELLED', '2026-12-10 19:36:38.37051+07');
INSERT INTO barbershop.branch_opening_hour VALUES (28, 1, 7, '01:25:00', '19:23:00', '2026-12-11', NULL, 'CANCELLED', '2026-12-11 01:24:18.575851+07');
INSERT INTO barbershop.branch_opening_hour VALUES (36, 2, 1, '08:00:00', '21:00:00', '2026-12-01', NULL, 'ACTIVE', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.branch_opening_hour VALUES (37, 2, 2, '08:00:00', '21:00:00', '2026-12-01', NULL, 'ACTIVE', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.branch_opening_hour VALUES (38, 2, 3, '08:00:00', '21:00:00', '2026-12-01', NULL, 'ACTIVE', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.branch_opening_hour VALUES (39, 2, 4, '08:00:00', '21:00:00', '2026-12-01', NULL, 'ACTIVE', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.branch_opening_hour VALUES (40, 2, 5, '08:00:00', '21:00:00', '2026-12-01', NULL, 'ACTIVE', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.branch_opening_hour VALUES (41, 2, 6, '08:00:00', '21:00:00', '2026-12-01', NULL, 'ACTIVE', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.branch_opening_hour VALUES (42, 2, 7, '08:00:00', '21:00:00', '2026-12-01', NULL, 'ACTIVE', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.branch_opening_hour VALUES (29, 1, 1, '08:00:00', '21:00:00', '2026-12-01', NULL, 'CANCELLED', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.branch_opening_hour VALUES (30, 1, 2, '08:00:00', '21:00:00', '2026-12-01', NULL, 'CANCELLED', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.branch_opening_hour VALUES (31, 1, 3, '08:00:00', '21:00:00', '2026-12-01', NULL, 'CANCELLED', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.branch_opening_hour VALUES (32, 1, 4, '08:00:00', '21:00:00', '2026-12-01', NULL, 'CANCELLED', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.branch_opening_hour VALUES (33, 1, 5, '08:00:00', '21:00:00', '2026-12-01', NULL, 'CANCELLED', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.branch_opening_hour VALUES (34, 1, 6, '08:00:00', '21:00:00', '2026-12-01', NULL, 'CANCELLED', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.branch_opening_hour VALUES (35, 1, 7, '08:00:00', '21:00:00', '2026-12-01', NULL, 'CANCELLED', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.branch_opening_hour VALUES (43, 1, 1, '08:00:00', '21:00:00', '2026-12-01', NULL, 'ACTIVE', '2026-12-11 06:10:52.746497+07');
INSERT INTO barbershop.branch_opening_hour VALUES (44, 1, 2, '08:00:00', '21:00:00', '2026-12-01', NULL, 'ACTIVE', '2026-12-11 06:10:52.746497+07');
INSERT INTO barbershop.branch_opening_hour VALUES (45, 1, 3, '08:00:00', '21:00:00', '2026-12-01', NULL, 'ACTIVE', '2026-12-11 06:10:52.746497+07');
INSERT INTO barbershop.branch_opening_hour VALUES (46, 1, 4, '08:00:00', '21:00:00', '2026-12-01', NULL, 'ACTIVE', '2026-12-11 06:10:52.746497+07');
INSERT INTO barbershop.branch_opening_hour VALUES (47, 1, 5, '08:00:00', '21:00:00', '2026-12-01', NULL, 'ACTIVE', '2026-12-11 06:10:52.746497+07');
INSERT INTO barbershop.branch_opening_hour VALUES (48, 1, 6, '08:00:00', '21:00:00', '2026-12-01', NULL, 'ACTIVE', '2026-12-11 06:10:52.746497+07');
INSERT INTO barbershop.branch_opening_hour VALUES (49, 1, 7, '08:00:00', '21:00:00', '2026-12-01', NULL, 'ACTIVE', '2026-12-11 06:10:52.746497+07');


--
-- Data for Name: branch_schedule; Type: TABLE DATA; Schema: barbershop; Owner: -
--

INSERT INTO barbershop.branch_schedule VALUES (1, 1, '2026-12-20 08:00:00+07', '2026-12-20 22:00:00+07', 'OPEN', 'ACTIVE', 'Mở tăng cường cuối tuần phục vụ khách dịp lễ', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.branch_schedule VALUES (2, 1, '2026-12-25 18:00:00+07', '2026-12-25 21:00:00+07', 'CLOSED', 'ACTIVE', 'Bảo trì định kỳ hệ thống ghế gội', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');


--
-- Data for Name: certification; Type: TABLE DATA; Schema: barbershop; Owner: -
--

INSERT INTO barbershop.certification VALUES (1, 4, 'Chứng chỉ Toni&Guy Fade Mastery', 'Toni&Guy Academy', '2022-05-10', NULL, NULL, 'VERIFIED', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.certification VALUES (2, 4, 'An toàn vệ sinh dụng cụ Barber', 'Sở Y tế TP.HCM', '2026-10-01', '2028-10-01', NULL, 'PENDING', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.certification VALUES (3, 5, 'Master Barber International Diploma', 'Wahl Education', '2020-08-20', NULL, NULL, 'VERIFIED', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.certification VALUES (4, 5, 'Kỹ thuật Uốn & Nhuộm Thời trang', 'Schwarzkopf Pro VN', '2023-02-14', NULL, NULL, 'VERIFIED', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.certification VALUES (5, 7, 'Chứng chỉ Barber Cơ bản 4M1W', '4M1W Academy', '2024-01-15', NULL, NULL, 'VERIFIED', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.certification VALUES (6, 8, 'Asian Men Hair Design Award', 'Vietnam Barber Expo', '2021-11-11', NULL, NULL, 'VERIFIED', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');


--
-- Data for Name: customer; Type: TABLE DATA; Schema: barbershop; Owner: -
--

INSERT INTO barbershop.customer VALUES (9, 8, 1, 'Cắt Side Part 7/3, sấy nhẹ giữ nếp tự nhiên.', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.customer VALUES (3, 5, 1, 'Tóc dày xoăn nhẹ, ưu tiên tỉa layer thoáng.', '2026-12-10 19:02:22.702877+07', '2026-12-11 06:10:52.746497+07');
INSERT INTO barbershop.customer VALUES (6, 4, 2, 'Cắt gọn 2 bên, gội thư giãn.', '2026-12-10 19:27:36.812873+07', '2026-12-11 06:10:52.746497+07');
INSERT INTO barbershop.customer VALUES (2, 4, 3, 'Undercut 2 bên cạo sát 3mm, giữ mái dài vừa phải.', '2026-12-10 19:02:22.702877+07', '2026-12-11 07:52:02.111228+07');
INSERT INTO barbershop.customer VALUES (10, NULL, NULL, NULL, '2026-12-11 07:53:24.873326+07', '2026-12-11 07:53:24.873326+07');
INSERT INTO barbershop.customer VALUES (11, NULL, NULL, NULL, '2026-12-11 07:56:05.018457+07', '2026-12-11 07:56:05.018457+07');
INSERT INTO barbershop.customer VALUES (12, NULL, 1, NULL, '2026-12-15 23:48:00.609367+07', '2026-12-16 07:58:35.491071+07');


--
-- Data for Name: customer_tier; Type: TABLE DATA; Schema: barbershop; Owner: -
--

INSERT INTO barbershop.customer_tier VALUES (1, 'Thân thiết', 'Khách quay lại thường xuyên', 'ACTIVE', '2026-12-10 19:02:22.702877+07', '2026-12-10 19:02:22.702877+07');
INSERT INTO barbershop.customer_tier VALUES (2, 'Khách mới', 'Khách mới đăng ký hoặc mới đến lần đầu', 'ACTIVE', '2026-12-10 19:02:22.702877+07', '2026-12-10 19:02:22.702877+07');
INSERT INTO barbershop.customer_tier VALUES (3, 'VIP Gold', 'Khách chi tiêu cao, ưu tiên chăm sóc', 'ACTIVE', '2026-12-10 19:02:22.702877+07', '2026-12-10 19:02:22.702877+07');


--
-- Data for Name: notification; Type: TABLE DATA; Schema: barbershop; Owner: -
--

INSERT INTO barbershop.notification VALUES (5, 12, 'EMAIL', 'CONFIRMATION', 'khach2.test@4m1w.local', '{"code":"BK-DEMO-007","message":"Lịch hẹn đã được xác nhận thành công."}', '2026-12-10 01:57:17.140487+07', '2026-12-10 01:57:17.140487+07', 'SENT', 1, 'NOTIF-DEMO-001', 'MAIL-OK-001', NULL, '2026-12-10 01:57:17.140487+07', '2026-12-10 01:57:17.140487+07');
INSERT INTO barbershop.notification VALUES (6, 12, 'ZALO', 'BOOKED', '0900000002', '{"code":"BK-DEMO-008","message":"Bạn vừa đặt lịch cắt tóc tại 4M1W Thủ Đức."}', '2026-12-10 23:57:17.140487+07', '2026-12-10 23:57:17.140487+07', 'SENT', 1, 'NOTIF-DEMO-002', 'ZALO-OK-002', NULL, '2026-12-10 23:57:17.140487+07', '2026-12-10 23:57:17.140487+07');
INSERT INTO barbershop.notification VALUES (8, 15, 'SMS', 'CONFIRMATION', '0900000003', '{"code":"BK-DEMO-009","message":"Nhắc thanh toán cọc giữ chỗ BK-DEMO-009."}', '2026-12-11 01:27:17.140487+07', NULL, 'FAILED', 2, 'NOTIF-DEMO-004', NULL, 'Gateway timeout từ nhà mạng giả lập - có thể bấm Gửi lại.', '2026-12-11 00:57:17.140487+07', '2026-12-11 01:27:17.140487+07');
INSERT INTO barbershop.notification VALUES (9, 12, 'EMAIL', 'CANCELLED', 'hominhlanhat123@gmail.com', '{"code":"BK-DEMO-010","message":"Lịch hẹn BK-DEMO-010 đã được hủy."}', '2026-12-10 20:57:17.140487+07', NULL, 'CANCELLED', 0, 'NOTIF-DEMO-005', NULL, NULL, '2026-12-10 20:57:17.140487+07', '2026-12-10 20:57:17.140487+07');
INSERT INTO barbershop.notification VALUES (22, 24, 'EMAIL', 'BOOKED', 'khach1.test@4m1w.local', '{"appointmentCode":"BH-20261211-6545","appointmentId":20,"scheduleId":24,"serviceName":"Combo Gội - Cắt - Tạo Kiểu VIP","contactName":"Phạm Gia Huy","startsAt":"2026-12-11T10:00+07:00","type":"BOOKED","channel":"EMAIL"}', '2026-12-11 07:36:52.890535+07', '2026-12-11 07:37:29.687741+07', 'SENT', 1, 'BOOKED-24-186139e7-7433-436f-8b90-137753a51aec', 'LOCAL-22-1', NULL, '2026-12-11 07:36:52.890535+07', '2026-12-11 07:37:33.505102+07');
INSERT INTO barbershop.notification VALUES (23, 25, 'EMAIL', 'BOOKED', 'khach1.test@4m1w.local', '{"appointmentCode":"BH-20261211-6545","appointmentId":20,"scheduleId":25,"serviceName":"Combo Gội - Cắt - Tạo Kiểu VIP","contactName":"Phạm Gia Huy","startsAt":"2026-12-11T10:30+07:00","type":"BOOKED","channel":"EMAIL"}', '2026-12-11 07:36:54.782034+07', '2026-12-11 07:37:29.687741+07', 'SENT', 1, 'BOOKED-25-d0710d70-8e0e-46c6-9c54-a862e29c059a', 'LOCAL-23-1', NULL, '2026-12-11 07:36:54.782034+07', '2026-12-11 07:37:33.505102+07');
INSERT INTO barbershop.notification VALUES (24, 26, 'EMAIL', 'BOOKED', 'ngohoangtruongdat2@gmail.com', '{"appointmentCode":"BH-20261211-4798","appointmentId":21,"scheduleId":26,"serviceName":"Gội đầu thư giãn","contactName":"Ngô Hoàng Trường Đạt","startsAt":"2026-12-11T09:30+07:00","type":"BOOKED","channel":"EMAIL"}', '2026-12-11 07:54:14.315125+07', '2026-12-11 07:54:21.583908+07', 'SENT', 1, 'BOOKED-26-10e319cf-9676-4701-a20d-d29b22e9893c', 'LOCAL-24-1', NULL, '2026-12-11 07:54:14.315125+07', '2026-12-11 07:54:25.416743+07');
INSERT INTO barbershop.notification VALUES (25, 27, 'EMAIL', 'BOOKED', 'ngohoangtruongdat2@gmail.com', '{"appointmentCode":"BH-20261211-4798","appointmentId":21,"scheduleId":27,"serviceName":"Combo Uốn Nhuộm Thời Trang","contactName":"Ngô Hoàng Trường Đạt","startsAt":"2026-12-11T10:00+07:00","type":"BOOKED","channel":"EMAIL"}', '2026-12-11 07:54:16.326374+07', '2026-12-11 07:54:21.583908+07', 'SENT', 1, 'BOOKED-27-02773062-d27c-4782-b056-bc9670db6f2b', 'LOCAL-25-1', NULL, '2026-12-11 07:54:16.326374+07', '2026-12-11 07:54:25.416743+07');
INSERT INTO barbershop.notification VALUES (26, 28, 'EMAIL', 'BOOKED', 'ngohoangtruongdat2@gmail.com', '{"appointmentCode":"BH-20261211-4798","appointmentId":21,"scheduleId":28,"serviceName":"Combo Uốn Nhuộm Thời Trang","contactName":"Ngô Hoàng Trường Đạt","startsAt":"2026-12-11T10:30+07:00","type":"BOOKED","channel":"EMAIL"}', '2026-12-11 07:54:18.068525+07', '2026-12-11 07:54:21.583908+07', 'SENT', 1, 'BOOKED-28-35ab04a1-9854-44f3-b1da-49cb9627c83e', 'LOCAL-26-1', NULL, '2026-12-11 07:54:18.068525+07', '2026-12-11 07:54:25.416743+07');
INSERT INTO barbershop.notification VALUES (27, 29, 'EMAIL', 'BOOKED', 'ngohoangtruongdat2@gmail.com', '{"appointmentCode":"BH-20261211-4798","appointmentId":21,"scheduleId":29,"serviceName":"Combo Uốn Nhuộm Thời Trang","contactName":"Ngô Hoàng Trường Đạt","startsAt":"2026-12-11T11:00+07:00","type":"BOOKED","channel":"EMAIL"}', '2026-12-11 07:54:20.039565+07', '2026-12-11 07:54:21.583908+07', 'SENT', 1, 'BOOKED-29-9e304c3c-4880-41e9-bf92-0472b8689129', 'LOCAL-27-1', NULL, '2026-12-11 07:54:20.039565+07', '2026-12-11 07:54:25.416743+07');
INSERT INTO barbershop.notification VALUES (28, 30, 'EMAIL', 'BOOKED', 'khach2.test@4m1w.local', '{"appointmentCode":"BH-20261211-8282","appointmentId":22,"scheduleId":30,"serviceName":"Gội đầu thư giãn","contactName":"Võ Quốc Bảo","startsAt":"2026-12-11T17:00+07:00","type":"BOOKED","channel":"EMAIL"}', '2026-12-11 08:15:32.01247+07', '2026-12-11 08:15:49.049842+07', 'SENT', 1, 'BOOKED-30-aeeaaba0-07bf-4ddc-ac9f-29038983b397', 'LOCAL-28-1', NULL, '2026-12-11 08:15:32.01247+07', '2026-12-11 08:15:52.930605+07');
INSERT INTO barbershop.notification VALUES (29, 31, 'EMAIL', 'BOOKED', 'khach2.test@4m1w.local', '{"appointmentCode":"BH-20261211-8212","appointmentId":23,"scheduleId":31,"serviceName":"Tạo kiểu Pompadour","contactName":"Võ Quốc Bảo","startsAt":"2026-12-11T17:30+07:00","type":"BOOKED","channel":"EMAIL"}', '2026-12-11 08:39:17.092703+07', '2026-12-11 08:39:19.266248+07', 'SENT', 1, 'BOOKED-31-19cc0f9f-af34-45b2-b12e-594d3a61e758', 'LOCAL-29-1', NULL, '2026-12-11 08:39:17.092703+07', '2026-12-11 08:39:19.154791+07');
INSERT INTO barbershop.notification VALUES (30, 32, 'EMAIL', 'BOOKED', 'ngohoangtruongdat2@gmail.com', '{"appointmentCode":"BH-20261211-7658","appointmentId":24,"scheduleId":32,"serviceName":"Cắt tóc nam cơ bản","contactName":"Ngô Hoàng Trường Đạt","startsAt":"2026-12-11T13:00+07:00","type":"BOOKED","channel":"EMAIL"}', '2026-12-11 09:27:12.682534+07', '2026-12-11 09:27:21.990082+07', 'SENT', 1, 'BOOKED-32-2b8b8582-5332-455c-825e-333fb1568eb2', 'LOCAL-30-1', NULL, '2026-12-11 09:27:12.682534+07', '2026-12-11 09:27:21.918281+07');
INSERT INTO barbershop.notification VALUES (31, 33, 'EMAIL', 'BOOKED', 'ngohoangtruongdat2@gmail.com', '{"appointmentCode":"BH-20261211-7658","appointmentId":24,"scheduleId":33,"serviceName":"Cắt tóc Fade","contactName":"Ngô Hoàng Trường Đạt","startsAt":"2026-12-11T13:30+07:00","type":"BOOKED","channel":"EMAIL"}', '2026-12-11 09:27:14.718756+07', '2026-12-11 09:27:21.990082+07', 'SENT', 1, 'BOOKED-33-9a030798-1b41-4655-8154-27b0832a329f', 'LOCAL-31-1', NULL, '2026-12-11 09:27:14.718756+07', '2026-12-11 09:27:21.918281+07');
INSERT INTO barbershop.notification VALUES (7, 17, 'SMS', 'REMINDER', '0900000008', '{"code":"BK-DEMO-011","message":"Nhắc lịch hẹn ngày mai 09:30 tại 4M1W Quận 1."}', '2026-12-13 01:57:17.140487+07', '2026-12-14 08:06:54.688848+07', 'SENT', 1, 'NOTIF-DEMO-003', 'LOCAL-7-1', NULL, '2026-12-11 01:57:17.140487+07', '2026-12-14 08:06:55.316158+07');
INSERT INTO barbershop.notification VALUES (32, 34, 'EMAIL', 'BOOKED', 'ngohoangtruongdat2@gmail.com', '{"appointmentCode":"BH-20261211-7658","appointmentId":24,"scheduleId":34,"serviceName":"Combo Uốn Nhuộm Thời Trang","contactName":"Ngô Hoàng Trường Đạt","startsAt":"2026-12-11T14:15+07:00","type":"BOOKED","channel":"EMAIL"}', '2026-12-11 09:27:16.619491+07', '2026-12-11 09:27:21.990082+07', 'SENT', 1, 'BOOKED-34-e61ee1c6-2813-4b7b-a8ff-3b9a1058ac2a', 'LOCAL-32-1', NULL, '2026-12-11 09:27:16.619491+07', '2026-12-11 09:27:21.918281+07');
INSERT INTO barbershop.notification VALUES (33, 35, 'EMAIL', 'BOOKED', 'ngohoangtruongdat2@gmail.com', '{"appointmentCode":"BH-20261211-7658","appointmentId":24,"scheduleId":35,"serviceName":"Combo Uốn Nhuộm Thời Trang","contactName":"Ngô Hoàng Trường Đạt","startsAt":"2026-12-11T14:45+07:00","type":"BOOKED","channel":"EMAIL"}', '2026-12-11 09:27:18.340581+07', '2026-12-11 09:27:21.990082+07', 'SENT', 1, 'BOOKED-35-2bac6096-7af5-4d78-9357-c71a0e87b5e5', 'LOCAL-33-1', NULL, '2026-12-11 09:27:18.340581+07', '2026-12-11 09:27:21.918281+07');
INSERT INTO barbershop.notification VALUES (34, 36, 'EMAIL', 'BOOKED', 'ngohoangtruongdat2@gmail.com', '{"appointmentCode":"BH-20261211-7658","appointmentId":24,"scheduleId":36,"serviceName":"Combo Uốn Nhuộm Thời Trang","contactName":"Ngô Hoàng Trường Đạt","startsAt":"2026-12-11T15:15+07:00","type":"BOOKED","channel":"EMAIL"}', '2026-12-11 09:27:20.033417+07', '2026-12-11 09:27:21.990082+07', 'SENT', 1, 'BOOKED-36-06e101d3-b608-43b3-a4bf-ecff40a6329b', 'LOCAL-34-1', NULL, '2026-12-11 09:27:20.033417+07', '2026-12-11 09:27:21.918281+07');


--
-- Data for Name: password_reset_token; Type: TABLE DATA; Schema: barbershop; Owner: -
--

INSERT INTO barbershop.password_reset_token VALUES (1, 6, 'b4ebd53ace06370892e78f540c0337c11b129d1b316542bd8b261e0db7a8bafc', '2026-12-10 19:55:26.223095+07', '2026-12-10 19:42:51.078817+07', '2026-12-10 19:40:26.223095+07', '2026-12-10 19:42:51.210491+07');
INSERT INTO barbershop.password_reset_token VALUES (2, 6, '369ff751882c71522740f74605e66b4839c53f9232a693efa9648812a0f751d0', '2026-12-10 19:57:51.078817+07', '2026-12-10 19:45:58.598842+07', '2026-12-10 19:42:51.078817+07', '2026-12-10 19:45:58.730598+07');
INSERT INTO barbershop.password_reset_token VALUES (3, 6, 'b2ca46e56f5bc699c1f0c0318e7d4dc7f1b60f1ac4873d837ba679ee1bba1fa9', '2026-12-10 20:00:58.598842+07', '2026-12-10 19:47:27.041267+07', '2026-12-10 19:45:58.598842+07', '2026-12-10 19:47:27.17496+07');
INSERT INTO barbershop.password_reset_token VALUES (4, 6, 'b7806a3e9cedd4de69efc0349cb7bf9164509eac4f90a9cfbb1325f03047d102', '2026-12-10 20:02:27.041267+07', '2026-12-10 19:50:39.464158+07', '2026-12-10 19:47:27.041267+07', '2026-12-10 19:50:39.60063+07');
INSERT INTO barbershop.password_reset_token VALUES (5, 6, '173c2353018a556f091ebcb207d9cb11476d1c9d2c5c6f361ab7b46237e07640', '2026-12-10 20:05:39.464158+07', '2026-12-10 19:54:18.964791+07', '2026-12-10 19:50:39.464158+07', '2026-12-10 19:54:19.104179+07');
INSERT INTO barbershop.password_reset_token VALUES (6, 6, 'ab053e71f187af32351516570164895191fcd1eae714b970386ff40739ea86aa', '2026-12-10 20:09:18.964791+07', '2026-12-10 19:54:56.89357+07', '2026-12-10 19:54:18.964791+07', '2026-12-10 19:54:57.033936+07');


--
-- Data for Name: payment; Type: TABLE DATA; Schema: barbershop; Owner: -
--

INSERT INTO barbershop.payment VALUES (1, 5, NULL, 120000.00, 'EWALLET', 'COLLECTION', 'SUCCEEDED', 'TX-DEMO-001', 'IDEMP-DEMO-001', '2026-12-06 10:30:00+07', '2026-12-06 10:30:00+07', '2026-12-06 10:30:00+07');
INSERT INTO barbershop.payment VALUES (2, 6, NULL, 180000.00, 'BANK_TRANSFER', 'COLLECTION', 'SUCCEEDED', 'TX-DEMO-002', 'IDEMP-DEMO-002', '2026-12-08 14:45:00+07', '2026-12-08 14:45:00+07', '2026-12-08 14:45:00+07');
INSERT INTO barbershop.payment VALUES (3, 7, NULL, 290000.00, 'CARD', 'COLLECTION', 'SUCCEEDED', 'TX-DEMO-003', 'IDEMP-DEMO-003', '2026-12-09 11:15:00+07', '2026-12-09 11:15:00+07', '2026-12-09 11:15:00+07');
INSERT INTO barbershop.payment VALUES (4, 8, NULL, 50000.00, 'BANK_TRANSFER', 'COLLECTION', 'SUCCEEDED', 'TX-DEMO-004', 'IDEMP-DEMO-004', '2026-12-09 01:57:17.140487+07', '2026-12-09 01:57:17.140487+07', '2026-12-09 01:57:17.140487+07');
INSERT INTO barbershop.payment VALUES (5, 9, NULL, 150000.00, 'CASH', 'COLLECTION', 'SUCCEEDED', 'TX-DEMO-005', 'IDEMP-DEMO-005', '2026-12-10 11:45:00+07', '2026-12-10 11:45:00+07', '2026-12-10 11:45:00+07');
INSERT INTO barbershop.payment VALUES (6, 9, 5, 30000.00, 'CASH', 'REFUND', 'SUCCEEDED', 'TX-DEMO-005-REF', 'IDEMP-DEMO-005-REF', '2026-12-10 12:15:00+07', '2026-12-10 12:15:00+07', '2026-12-10 12:15:00+07');
INSERT INTO barbershop.payment VALUES (7, 11, NULL, 50000.00, 'EWALLET', 'COLLECTION', 'SUCCEEDED', 'TX-DEMO-007', 'IDEMP-DEMO-007', '2026-12-10 01:57:17.140487+07', '2026-12-10 01:57:17.140487+07', '2026-12-10 01:57:17.140487+07');


--
-- Data for Name: payment_allocation; Type: TABLE DATA; Schema: barbershop; Owner: -
--

INSERT INTO barbershop.payment_allocation VALUES (1, 5, 120000.00);
INSERT INTO barbershop.payment_allocation VALUES (2, 6, 180000.00);
INSERT INTO barbershop.payment_allocation VALUES (3, 7, 290000.00);
INSERT INTO barbershop.payment_allocation VALUES (4, 8, 50000.00);
INSERT INTO barbershop.payment_allocation VALUES (5, 9, 150000.00);
INSERT INTO barbershop.payment_allocation VALUES (7, 11, 50000.00);


--
-- Data for Name: review; Type: TABLE DATA; Schema: barbershop; Owner: -
--

INSERT INTO barbershop.review VALUES (1, 5, 5.0, 'Thợ cắt rất tỉ mỉ, đường fade đều và tư vấn kiểu hợp khuôn mặt.', 'PUBLISHED', '2026-12-06 11:30:00+07', '2026-12-06 11:30:00+07');
INSERT INTO barbershop.review VALUES (2, 6, 5.0, 'Fade cực mượt, không gian tiệm sạch sẽ sang trọng.', 'PUBLISHED', '2026-12-08 16:45:00+07', '2026-12-08 16:45:00+07');
INSERT INTO barbershop.review VALUES (3, 7, 5.0, 'Gội massage da đầu rất đã, đúng giờ hẹn.', 'PUBLISHED', '2026-12-09 11:30:00+07', '2026-12-09 11:30:00+07');
INSERT INTO barbershop.review VALUES (4, 8, 5.0, 'Master cắt cực chuẩn, vào nếp đẹp tự nhiên.', 'PUBLISHED', '2026-12-09 12:15:00+07', '2026-12-09 12:15:00+07');
INSERT INTO barbershop.review VALUES (5, 10, 4.0, 'Cắt khá ổn, đợi hơi lâu 5 phút.', 'HIDDEN', '2026-12-10 12:45:00+07', '2026-12-16 07:57:06.311406+07');


--
-- Data for Name: schedule_template; Type: TABLE DATA; Schema: barbershop; Owner: -
--

INSERT INTO barbershop.schedule_template VALUES (2, 4, 1, '01:25:00', '17:00:00', 'WORKING', '2026-12-11', '2026-12-25', 'INACTIVE', '2026-12-11 01:24:41.722827+07', '2026-12-11 01:38:00.422989+07');
INSERT INTO barbershop.schedule_template VALUES (1, 4, 1, '09:00:00', '17:00:00', 'WORKING', '2026-12-10', '2026-12-10', 'INACTIVE', '2026-12-10 19:39:14.27902+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.schedule_template VALUES (3, 4, 1, '09:00:00', '17:00:00', 'WORKING', '2026-12-11', '2026-12-25', 'INACTIVE', '2026-12-11 01:37:58.954853+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.schedule_template VALUES (4, 4, 1, '08:00:00', '20:00:00', 'WORKING', '2026-12-01', '2027-01-10', 'ACTIVE', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.schedule_template VALUES (5, 4, 1, '12:30:00', '13:30:00', 'BREAK', '2026-12-01', '2027-01-10', 'ACTIVE', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.schedule_template VALUES (6, 5, 1, '08:00:00', '20:00:00', 'WORKING', '2026-12-01', '2027-01-10', 'ACTIVE', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.schedule_template VALUES (7, 5, 1, '12:00:00', '13:00:00', 'BREAK', '2026-12-01', '2027-01-10', 'ACTIVE', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.schedule_template VALUES (8, 7, 1, '08:00:00', '20:00:00', 'WORKING', '2026-12-01', '2027-01-10', 'ACTIVE', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.schedule_template VALUES (9, 7, 1, '13:00:00', '14:00:00', 'BREAK', '2026-12-01', '2027-01-10', 'ACTIVE', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.schedule_template VALUES (10, 8, 1, '08:00:00', '20:00:00', 'WORKING', '2026-12-01', '2027-01-10', 'ACTIVE', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.schedule_template VALUES (11, 8, 1, '12:30:00', '13:30:00', 'BREAK', '2026-12-01', '2027-01-10', 'ACTIVE', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.schedule_template VALUES (12, 4, 2, '08:00:00', '20:00:00', 'WORKING', '2026-12-01', '2027-01-10', 'ACTIVE', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.schedule_template VALUES (13, 4, 2, '12:30:00', '13:30:00', 'BREAK', '2026-12-01', '2027-01-10', 'ACTIVE', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.schedule_template VALUES (14, 5, 2, '08:00:00', '20:00:00', 'WORKING', '2026-12-01', '2027-01-10', 'ACTIVE', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.schedule_template VALUES (15, 5, 2, '12:00:00', '13:00:00', 'BREAK', '2026-12-01', '2027-01-10', 'ACTIVE', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.schedule_template VALUES (16, 7, 2, '08:00:00', '20:00:00', 'WORKING', '2026-12-01', '2027-01-10', 'ACTIVE', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.schedule_template VALUES (17, 7, 2, '13:00:00', '14:00:00', 'BREAK', '2026-12-01', '2027-01-10', 'ACTIVE', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.schedule_template VALUES (18, 8, 2, '08:00:00', '20:00:00', 'WORKING', '2026-12-01', '2027-01-10', 'ACTIVE', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.schedule_template VALUES (19, 8, 2, '12:30:00', '13:30:00', 'BREAK', '2026-12-01', '2027-01-10', 'ACTIVE', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.schedule_template VALUES (20, 4, 3, '08:00:00', '20:00:00', 'WORKING', '2026-12-01', '2027-01-10', 'ACTIVE', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.schedule_template VALUES (21, 4, 3, '12:30:00', '13:30:00', 'BREAK', '2026-12-01', '2027-01-10', 'ACTIVE', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.schedule_template VALUES (22, 5, 3, '08:00:00', '20:00:00', 'WORKING', '2026-12-01', '2027-01-10', 'ACTIVE', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.schedule_template VALUES (23, 5, 3, '12:00:00', '13:00:00', 'BREAK', '2026-12-01', '2027-01-10', 'ACTIVE', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.schedule_template VALUES (24, 7, 3, '08:00:00', '20:00:00', 'WORKING', '2026-12-01', '2027-01-10', 'ACTIVE', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.schedule_template VALUES (25, 7, 3, '13:00:00', '14:00:00', 'BREAK', '2026-12-01', '2027-01-10', 'ACTIVE', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.schedule_template VALUES (26, 8, 3, '08:00:00', '20:00:00', 'WORKING', '2026-12-01', '2027-01-10', 'ACTIVE', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.schedule_template VALUES (27, 8, 3, '12:30:00', '13:30:00', 'BREAK', '2026-12-01', '2027-01-10', 'ACTIVE', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.schedule_template VALUES (28, 4, 4, '08:00:00', '20:00:00', 'WORKING', '2026-12-01', '2027-01-10', 'ACTIVE', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.schedule_template VALUES (29, 4, 4, '12:30:00', '13:30:00', 'BREAK', '2026-12-01', '2027-01-10', 'ACTIVE', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.schedule_template VALUES (30, 5, 4, '08:00:00', '20:00:00', 'WORKING', '2026-12-01', '2027-01-10', 'ACTIVE', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.schedule_template VALUES (31, 5, 4, '12:00:00', '13:00:00', 'BREAK', '2026-12-01', '2027-01-10', 'ACTIVE', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.schedule_template VALUES (32, 7, 4, '08:00:00', '20:00:00', 'WORKING', '2026-12-01', '2027-01-10', 'ACTIVE', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.schedule_template VALUES (33, 7, 4, '13:00:00', '14:00:00', 'BREAK', '2026-12-01', '2027-01-10', 'ACTIVE', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.schedule_template VALUES (34, 8, 4, '08:00:00', '20:00:00', 'WORKING', '2026-12-01', '2027-01-10', 'ACTIVE', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.schedule_template VALUES (35, 8, 4, '12:30:00', '13:30:00', 'BREAK', '2026-12-01', '2027-01-10', 'ACTIVE', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.schedule_template VALUES (36, 4, 5, '08:00:00', '20:00:00', 'WORKING', '2026-12-01', '2027-01-10', 'ACTIVE', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.schedule_template VALUES (37, 4, 5, '12:30:00', '13:30:00', 'BREAK', '2026-12-01', '2027-01-10', 'ACTIVE', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.schedule_template VALUES (38, 5, 5, '08:00:00', '20:00:00', 'WORKING', '2026-12-01', '2027-01-10', 'ACTIVE', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.schedule_template VALUES (39, 5, 5, '12:00:00', '13:00:00', 'BREAK', '2026-12-01', '2027-01-10', 'ACTIVE', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.schedule_template VALUES (40, 7, 5, '08:00:00', '20:00:00', 'WORKING', '2026-12-01', '2027-01-10', 'ACTIVE', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.schedule_template VALUES (41, 7, 5, '13:00:00', '14:00:00', 'BREAK', '2026-12-01', '2027-01-10', 'ACTIVE', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.schedule_template VALUES (42, 8, 5, '08:00:00', '20:00:00', 'WORKING', '2026-12-01', '2027-01-10', 'ACTIVE', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.schedule_template VALUES (43, 8, 5, '12:30:00', '13:30:00', 'BREAK', '2026-12-01', '2027-01-10', 'ACTIVE', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.schedule_template VALUES (44, 4, 6, '08:00:00', '20:00:00', 'WORKING', '2026-12-01', '2027-01-10', 'ACTIVE', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.schedule_template VALUES (45, 4, 6, '12:30:00', '13:30:00', 'BREAK', '2026-12-01', '2027-01-10', 'ACTIVE', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.schedule_template VALUES (46, 5, 6, '08:00:00', '20:00:00', 'WORKING', '2026-12-01', '2027-01-10', 'ACTIVE', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.schedule_template VALUES (47, 5, 6, '12:00:00', '13:00:00', 'BREAK', '2026-12-01', '2027-01-10', 'ACTIVE', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.schedule_template VALUES (48, 7, 6, '08:00:00', '20:00:00', 'WORKING', '2026-12-01', '2027-01-10', 'ACTIVE', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.schedule_template VALUES (49, 7, 6, '13:00:00', '14:00:00', 'BREAK', '2026-12-01', '2027-01-10', 'ACTIVE', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.schedule_template VALUES (50, 8, 6, '08:00:00', '20:00:00', 'WORKING', '2026-12-01', '2027-01-10', 'ACTIVE', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.schedule_template VALUES (51, 8, 6, '12:30:00', '13:30:00', 'BREAK', '2026-12-01', '2027-01-10', 'ACTIVE', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.schedule_template VALUES (52, 4, 7, '08:00:00', '20:00:00', 'WORKING', '2026-12-01', '2027-01-10', 'ACTIVE', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.schedule_template VALUES (53, 4, 7, '12:30:00', '13:30:00', 'BREAK', '2026-12-01', '2027-01-10', 'ACTIVE', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.schedule_template VALUES (54, 5, 7, '08:00:00', '20:00:00', 'WORKING', '2026-12-01', '2027-01-10', 'ACTIVE', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.schedule_template VALUES (55, 5, 7, '12:00:00', '13:00:00', 'BREAK', '2026-12-01', '2027-01-10', 'ACTIVE', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.schedule_template VALUES (56, 7, 7, '08:00:00', '20:00:00', 'WORKING', '2026-12-01', '2027-01-10', 'ACTIVE', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.schedule_template VALUES (57, 7, 7, '13:00:00', '14:00:00', 'BREAK', '2026-12-01', '2027-01-10', 'ACTIVE', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.schedule_template VALUES (58, 8, 7, '08:00:00', '20:00:00', 'WORKING', '2026-12-01', '2027-01-10', 'ACTIVE', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.schedule_template VALUES (59, 8, 7, '12:30:00', '13:30:00', 'BREAK', '2026-12-01', '2027-01-10', 'ACTIVE', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');


--
-- Data for Name: service; Type: TABLE DATA; Schema: barbershop; Owner: -
--

INSERT INTO barbershop.service VALUES (4, 1, 3, 'Tạo kiểu Pompadour', 'Tạo kiểu Pompadour', 120000.00, '/img/work-pompadour.jpg', false, 'ACTIVE', '2026-12-10 19:36:38.37051+07', '2026-12-10 19:36:38.37051+07');
INSERT INTO barbershop.service VALUES (3, 1, 2, 'Gội đầu thư giãn', 'Gội đầu và massage da đầu', 60000.00, '/img/work-beard-shave.jpg', false, 'ACTIVE', '2026-12-10 19:36:38.37051+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.service VALUES (5, 1, 1, 'Combo Gội - Cắt - Tạo Kiểu VIP', 'Trải nghiệm trọn gói 2 chặng: Gội xả thư giãn & tư vấn kiểu tóc, tiếp nối bằng Cắt Fade và sấy tạo kiểu chuyên sâu.', 240000.00, '/img/work-dye-silver.jpg', true, 'ACTIVE', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.service VALUES (6, 1, 3, 'Combo Uốn Nhuộm Thời Trang', 'Quy trình 3 chặng chuẩn salon: Vào thuốc (chờ kích nhiệt 30 phút), Xả phục hồi keratin và Cắt tỉa tạo kiểu.', 480000.00, '/img/work-dye-fashion.jpg', true, 'ACTIVE', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.service VALUES (7, 2, 1, 'Cắt tóc quý ông Quận 1', 'Cắt tỉa, cạo râu khăn nóng và tạo kiểu chuẩn quý ông.', 180000.00, '/img/work-textured-crop.jpg', false, 'ACTIVE', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.service VALUES (8, 2, 1, 'Skin Fade Cao Cấp', 'Fade chân mượt 0mm kết hợp gội dưỡng chất.', 220000.00, '/img/work-skin-fade.jpg', false, 'ACTIVE', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.service VALUES (9, 2, 2, 'Combo Thư Giãn & Cắt Tóc Q1', 'Combo 2 chặng: Cạo râu khăn nóng + Cắt tóc tạo kiểu.', 280000.00, '/img/work-beard-trim.jpg', true, 'ACTIVE', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.service VALUES (2, 1, 1, 'Cắt tóc Fade', 'Cắt Fade và hoàn thiện kiểu tóc', 180000.00, '/img/work-skin-fade.jpg', false, 'ACTIVE', '2026-12-10 19:36:38.37051+07', '2026-12-11 09:43:07.134009+07');
INSERT INTO barbershop.service VALUES (1, 1, 1, 'Cắt tóc nam cơ bản', 'Cắt và tạo kiểu tóc nam', 150000.00, '/img/work-textured-crop.jpg', false, 'ACTIVE', '2026-12-10 19:36:38.37051+07', '2026-12-11 09:43:27.841481+07');


--
-- Data for Name: service_category; Type: TABLE DATA; Schema: barbershop; Owner: -
--

INSERT INTO barbershop.service_category VALUES (1, 'Cắt tóc', 'Dịch vụ cắt và tạo kiểu tóc', 'ACTIVE', '2026-12-10 19:36:38.37051+07', '2026-12-10 19:36:38.37051+07');
INSERT INTO barbershop.service_category VALUES (2, 'Chăm sóc tóc', 'Gội đầu và chăm sóc tóc', 'ACTIVE', '2026-12-10 19:36:38.37051+07', '2026-12-10 19:36:38.37051+07');
INSERT INTO barbershop.service_category VALUES (3, 'Tạo kiểu', 'Uốn, nhuộm và tạo kiểu', 'ACTIVE', '2026-12-10 19:36:38.37051+07', '2026-12-10 19:36:38.37051+07');


--
-- Data for Name: service_combo_item; Type: TABLE DATA; Schema: barbershop; Owner: -
--



--
-- Data for Name: service_level_price; Type: TABLE DATA; Schema: barbershop; Owner: -
--

INSERT INTO barbershop.service_level_price VALUES (1, 1, 2, 100000.00, 'ACTIVE', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.service_level_price VALUES (2, 1, 3, 120000.00, 'ACTIVE', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.service_level_price VALUES (3, 1, 1, 150000.00, 'ACTIVE', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.service_level_price VALUES (4, 2, 2, 150000.00, 'ACTIVE', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.service_level_price VALUES (5, 2, 3, 180000.00, 'ACTIVE', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.service_level_price VALUES (6, 2, 1, 210000.00, 'ACTIVE', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.service_level_price VALUES (7, 4, 3, 140000.00, 'ACTIVE', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.service_level_price VALUES (8, 4, 1, 160000.00, 'ACTIVE', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.service_level_price VALUES (9, 5, 3, 260000.00, 'ACTIVE', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');
INSERT INTO barbershop.service_level_price VALUES (10, 5, 1, 290000.00, 'ACTIVE', '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07');


--
-- Data for Name: service_stage; Type: TABLE DATA; Schema: barbershop; Owner: -
--

INSERT INTO barbershop.service_stage VALUES (1, 1, 'Cắt tóc nam cơ bản', 'Cắt và tạo kiểu tóc nam', 1, 30, 0, true, '2026-12-10 19:36:38.37051+07', '2026-12-10 19:36:38.37051+07', NULL, NULL);
INSERT INTO barbershop.service_stage VALUES (2, 2, 'Cắt tóc Fade', 'Cắt Fade và hoàn thiện kiểu tóc', 1, 45, 0, true, '2026-12-10 19:36:38.37051+07', '2026-12-10 19:36:38.37051+07', NULL, NULL);
INSERT INTO barbershop.service_stage VALUES (3, 3, 'Gội đầu thư giãn', 'Gội đầu và massage da đầu', 1, 30, 0, true, '2026-12-10 19:36:38.37051+07', '2026-12-10 19:36:38.37051+07', NULL, NULL);
INSERT INTO barbershop.service_stage VALUES (4, 4, 'Tạo kiểu Pompadour', 'Tạo kiểu Pompadour', 1, 30, 0, true, '2026-12-10 19:36:38.37051+07', '2026-12-10 19:36:38.37051+07', NULL, NULL);
INSERT INTO barbershop.service_stage VALUES (5, 5, 'Gội xả & Tư vấn form tóc', 'Gội sạch, massage thư giãn da đầu và chọn form phù hợp.', 1, 30, 0, true, '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07', NULL, NULL);
INSERT INTO barbershop.service_stage VALUES (6, 5, 'Cắt Fade & Tạo kiểu hoàn thiện', 'Cắt tỉa chính xác, cạo viền và tạo kiểu sáp giữ nếp.', 2, 45, 0, true, '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07', NULL, NULL);
INSERT INTO barbershop.service_stage VALUES (7, 6, 'Xử lý nền & Vào thuốc', 'Kiểm tra chất tóc và vào thuốc uốn/nhuộm.', 1, 30, 30, true, '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07', NULL, NULL);
INSERT INTO barbershop.service_stage VALUES (8, 6, 'Xả thuốc & Hấp phục hồi', 'Xả sạch hóa chất và khóa ẩm keratin.', 2, 30, 0, true, '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07', NULL, NULL);
INSERT INTO barbershop.service_stage VALUES (9, 6, 'Cắt tỉa & Sấy tạo kiểu', 'Hoàn thiện form tóc và hướng dẫn chăm sóc tại nhà.', 3, 30, 0, true, '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07', NULL, NULL);
INSERT INTO barbershop.service_stage VALUES (10, 7, 'Cắt & Tạo kiểu quý ông', 'Cắt form, cạo viền và tạo kiểu sáp cao cấp.', 1, 45, 0, true, '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07', NULL, NULL);
INSERT INTO barbershop.service_stage VALUES (11, 8, 'Skin Fade & Gội xả', 'Fade chuyển tầng 0mm và gội sạch.', 1, 45, 0, true, '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07', NULL, NULL);
INSERT INTO barbershop.service_stage VALUES (12, 9, 'Cạo râu khăn nóng & Gội mặt', 'Ủ khăn nóng và cạo sạch thư giãn.', 1, 30, 0, true, '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07', NULL, NULL);
INSERT INTO barbershop.service_stage VALUES (13, 9, 'Cắt tỉa & Sấy tạo kiểu', 'Tạo kiểu tóc chuẩn form.', 2, 45, 0, true, '2026-12-11 01:57:17.140487+07', '2026-12-11 01:57:17.140487+07', NULL, NULL);


--
-- Data for Name: service_stage_barber; Type: TABLE DATA; Schema: barbershop; Owner: -
--



--
-- Data for Name: specialty; Type: TABLE DATA; Schema: barbershop; Owner: -
--

INSERT INTO barbershop.specialty VALUES (1, 'Cắt tóc nam', 'Cắt và tạo kiểu tóc nam', 'ACTIVE', '2026-12-10 19:36:38.37051+07', '2026-12-10 19:36:38.37051+07');
INSERT INTO barbershop.specialty VALUES (2, 'Uốn và nhuộm', 'Kỹ thuật uốn, nhuộm tóc', 'ACTIVE', '2026-12-10 19:36:38.37051+07', '2026-12-10 19:36:38.37051+07');
INSERT INTO barbershop.specialty VALUES (3, 'Chăm sóc tóc', 'Gội và chăm sóc tóc', 'ACTIVE', '2026-12-10 19:36:38.37051+07', '2026-12-10 19:36:38.37051+07');


--
-- Name: account_account_id_seq; Type: SEQUENCE SET; Schema: barbershop; Owner: -
--

SELECT pg_catalog.setval('barbershop.account_account_id_seq', 12, true);


--
-- Name: appointment_appointment_id_seq; Type: SEQUENCE SET; Schema: barbershop; Owner: -
--

SELECT pg_catalog.setval('barbershop.appointment_appointment_id_seq', 24, true);


--
-- Name: appointment_change_proposal_appointment_change_proposal_id_seq; Type: SEQUENCE SET; Schema: barbershop; Owner: -
--

SELECT pg_catalog.setval('barbershop.appointment_change_proposal_appointment_change_proposal_id_seq', 1, false);


--
-- Name: appointment_detail_appointment_detail_id_seq; Type: SEQUENCE SET; Schema: barbershop; Owner: -
--

SELECT pg_catalog.setval('barbershop.appointment_detail_appointment_detail_id_seq', 36, true);


--
-- Name: appointment_schedule_appointment_schedule_id_seq; Type: SEQUENCE SET; Schema: barbershop; Owner: -
--

SELECT pg_catalog.setval('barbershop.appointment_schedule_appointment_schedule_id_seq', 36, true);


--
-- Name: appointment_service_appointment_service_id_seq; Type: SEQUENCE SET; Schema: barbershop; Owner: -
--

SELECT pg_catalog.setval('barbershop.appointment_service_appointment_service_id_seq', 27, true);


--
-- Name: article_article_id_seq; Type: SEQUENCE SET; Schema: barbershop; Owner: -
--

SELECT pg_catalog.setval('barbershop.article_article_id_seq', 4, true);


--
-- Name: badge_rule_badge_rule_id_seq; Type: SEQUENCE SET; Schema: barbershop; Owner: -
--

SELECT pg_catalog.setval('barbershop.badge_rule_badge_rule_id_seq', 3, true);


--
-- Name: barber_commission_barber_commission_id_seq; Type: SEQUENCE SET; Schema: barbershop; Owner: -
--

SELECT pg_catalog.setval('barbershop.barber_commission_barber_commission_id_seq', 1, false);


--
-- Name: barber_commission_payout_barber_commission_payout_id_seq; Type: SEQUENCE SET; Schema: barbershop; Owner: -
--

SELECT pg_catalog.setval('barbershop.barber_commission_payout_barber_commission_payout_id_seq', 1, false);


--
-- Name: barber_level_barber_level_id_seq; Type: SEQUENCE SET; Schema: barbershop; Owner: -
--

SELECT pg_catalog.setval('barbershop.barber_level_barber_level_id_seq', 3, true);


--
-- Name: barber_pay_rate_barber_pay_rate_id_seq; Type: SEQUENCE SET; Schema: barbershop; Owner: -
--

SELECT pg_catalog.setval('barbershop.barber_pay_rate_barber_pay_rate_id_seq', 1, false);


--
-- Name: barber_portfolio_barber_portfolio_id_seq; Type: SEQUENCE SET; Schema: barbershop; Owner: -
--

SELECT pg_catalog.setval('barbershop.barber_portfolio_barber_portfolio_id_seq', 8, true);


--
-- Name: barber_schedule_barber_schedule_id_seq; Type: SEQUENCE SET; Schema: barbershop; Owner: -
--

SELECT pg_catalog.setval('barbershop.barber_schedule_barber_schedule_id_seq', 143, true);


--
-- Name: booking_hold_booking_hold_id_seq; Type: SEQUENCE SET; Schema: barbershop; Owner: -
--

SELECT pg_catalog.setval('barbershop.booking_hold_booking_hold_id_seq', 6, true);


--
-- Name: branch_branch_id_seq; Type: SEQUENCE SET; Schema: barbershop; Owner: -
--

SELECT pg_catalog.setval('barbershop.branch_branch_id_seq', 2, true);


--
-- Name: branch_daily_roster_branch_daily_roster_id_seq; Type: SEQUENCE SET; Schema: barbershop; Owner: -
--

SELECT pg_catalog.setval('barbershop.branch_daily_roster_branch_daily_roster_id_seq', 8, true);


--
-- Name: branch_opening_hour_branch_opening_hour_id_seq; Type: SEQUENCE SET; Schema: barbershop; Owner: -
--

SELECT pg_catalog.setval('barbershop.branch_opening_hour_branch_opening_hour_id_seq', 49, true);


--
-- Name: branch_schedule_branch_schedule_id_seq; Type: SEQUENCE SET; Schema: barbershop; Owner: -
--

SELECT pg_catalog.setval('barbershop.branch_schedule_branch_schedule_id_seq', 2, true);


--
-- Name: certification_certification_id_seq; Type: SEQUENCE SET; Schema: barbershop; Owner: -
--

SELECT pg_catalog.setval('barbershop.certification_certification_id_seq', 6, true);


--
-- Name: customer_tier_customer_tier_id_seq; Type: SEQUENCE SET; Schema: barbershop; Owner: -
--

SELECT pg_catalog.setval('barbershop.customer_tier_customer_tier_id_seq', 3, true);


--
-- Name: leave_request_leave_request_id_seq; Type: SEQUENCE SET; Schema: barbershop; Owner: -
--

SELECT pg_catalog.setval('barbershop.leave_request_leave_request_id_seq', 3, true);


--
-- Name: notification_notification_id_seq; Type: SEQUENCE SET; Schema: barbershop; Owner: -
--

SELECT pg_catalog.setval('barbershop.notification_notification_id_seq', 34, true);


--
-- Name: password_reset_token_password_reset_token_id_seq; Type: SEQUENCE SET; Schema: barbershop; Owner: -
--

SELECT pg_catalog.setval('barbershop.password_reset_token_password_reset_token_id_seq', 6, true);


--
-- Name: payment_payment_id_seq; Type: SEQUENCE SET; Schema: barbershop; Owner: -
--

SELECT pg_catalog.setval('barbershop.payment_payment_id_seq', 7, true);


--
-- Name: review_review_id_seq; Type: SEQUENCE SET; Schema: barbershop; Owner: -
--

SELECT pg_catalog.setval('barbershop.review_review_id_seq', 5, true);


--
-- Name: schedule_template_schedule_template_id_seq; Type: SEQUENCE SET; Schema: barbershop; Owner: -
--

SELECT pg_catalog.setval('barbershop.schedule_template_schedule_template_id_seq', 59, true);


--
-- Name: service_category_service_category_id_seq; Type: SEQUENCE SET; Schema: barbershop; Owner: -
--

SELECT pg_catalog.setval('barbershop.service_category_service_category_id_seq', 3, true);


--
-- Name: service_level_price_service_level_price_id_seq; Type: SEQUENCE SET; Schema: barbershop; Owner: -
--

SELECT pg_catalog.setval('barbershop.service_level_price_service_level_price_id_seq', 10, true);


--
-- Name: service_service_id_seq; Type: SEQUENCE SET; Schema: barbershop; Owner: -
--

SELECT pg_catalog.setval('barbershop.service_service_id_seq', 9, true);


--
-- Name: service_stage_service_stage_id_seq; Type: SEQUENCE SET; Schema: barbershop; Owner: -
--

SELECT pg_catalog.setval('barbershop.service_stage_service_stage_id_seq', 13, true);


--
-- Name: specialty_specialty_id_seq; Type: SEQUENCE SET; Schema: barbershop; Owner: -
--

SELECT pg_catalog.setval('barbershop.specialty_specialty_id_seq', 3, true);


--
-- Name: account account_phone_key; Type: CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.account
    ADD CONSTRAINT account_phone_key UNIQUE (phone);


--
-- Name: account account_pkey; Type: CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.account
    ADD CONSTRAINT account_pkey PRIMARY KEY (account_id);


--
-- Name: admin admin_pkey; Type: CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.admin
    ADD CONSTRAINT admin_pkey PRIMARY KEY (admin_id);


--
-- Name: appointment appointment_appointment_code_key; Type: CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.appointment
    ADD CONSTRAINT appointment_appointment_code_key UNIQUE (appointment_code);


--
-- Name: appointment_change_proposal appointment_change_proposal_pkey; Type: CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.appointment_change_proposal
    ADD CONSTRAINT appointment_change_proposal_pkey PRIMARY KEY (appointment_change_proposal_id);


--
-- Name: appointment_detail appointment_detail_pkey; Type: CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.appointment_detail
    ADD CONSTRAINT appointment_detail_pkey PRIMARY KEY (appointment_detail_id);


--
-- Name: appointment appointment_pkey; Type: CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.appointment
    ADD CONSTRAINT appointment_pkey PRIMARY KEY (appointment_id);


--
-- Name: appointment_schedule appointment_schedule_appointment_service_id_service_stage_i_key; Type: CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.appointment_schedule
    ADD CONSTRAINT appointment_schedule_appointment_service_id_service_stage_i_key UNIQUE (appointment_service_id, service_stage_id);


--
-- Name: appointment_schedule appointment_schedule_pkey; Type: CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.appointment_schedule
    ADD CONSTRAINT appointment_schedule_pkey PRIMARY KEY (appointment_schedule_id);


--
-- Name: appointment_service appointment_service_appointment_id_line_no_key; Type: CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.appointment_service
    ADD CONSTRAINT appointment_service_appointment_id_line_no_key UNIQUE (appointment_id, line_no);


--
-- Name: appointment_service appointment_service_pkey; Type: CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.appointment_service
    ADD CONSTRAINT appointment_service_pkey PRIMARY KEY (appointment_service_id);


--
-- Name: article article_pkey; Type: CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.article
    ADD CONSTRAINT article_pkey PRIMARY KEY (article_id);


--
-- Name: article_service article_service_pkey; Type: CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.article_service
    ADD CONSTRAINT article_service_pkey PRIMARY KEY (article_id, service_id);


--
-- Name: article article_slug_key; Type: CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.article
    ADD CONSTRAINT article_slug_key UNIQUE (slug);


--
-- Name: badge_rule badge_rule_name_key; Type: CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.badge_rule
    ADD CONSTRAINT badge_rule_name_key UNIQUE (name);


--
-- Name: badge_rule badge_rule_pkey; Type: CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.badge_rule
    ADD CONSTRAINT badge_rule_pkey PRIMARY KEY (badge_rule_id);


--
-- Name: badge_rule badge_rule_rank_order_key; Type: CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.badge_rule
    ADD CONSTRAINT badge_rule_rank_order_key UNIQUE (rank_order);


--
-- Name: barber_commission barber_commission_appointment_detail_id_key; Type: CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.barber_commission
    ADD CONSTRAINT barber_commission_appointment_detail_id_key UNIQUE (appointment_detail_id);


--
-- Name: barber_commission_payout barber_commission_payout_pkey; Type: CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.barber_commission_payout
    ADD CONSTRAINT barber_commission_payout_pkey PRIMARY KEY (barber_commission_payout_id);


--
-- Name: barber_commission barber_commission_pkey; Type: CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.barber_commission
    ADD CONSTRAINT barber_commission_pkey PRIMARY KEY (barber_commission_id);


--
-- Name: barber_level barber_level_name_key; Type: CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.barber_level
    ADD CONSTRAINT barber_level_name_key UNIQUE (name);


--
-- Name: barber_level barber_level_pkey; Type: CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.barber_level
    ADD CONSTRAINT barber_level_pkey PRIMARY KEY (barber_level_id);


--
-- Name: barber_level barber_level_rank_order_key; Type: CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.barber_level
    ADD CONSTRAINT barber_level_rank_order_key UNIQUE (rank_order);


--
-- Name: barber_pay_rate barber_pay_rate_pkey; Type: CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.barber_pay_rate
    ADD CONSTRAINT barber_pay_rate_pkey PRIMARY KEY (barber_pay_rate_id);


--
-- Name: barber barber_pkey; Type: CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.barber
    ADD CONSTRAINT barber_pkey PRIMARY KEY (barber_id);


--
-- Name: barber_portfolio barber_portfolio_pkey; Type: CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.barber_portfolio
    ADD CONSTRAINT barber_portfolio_pkey PRIMARY KEY (barber_portfolio_id);


--
-- Name: barber_schedule barber_schedule_appointment_detail_id_key; Type: CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.barber_schedule
    ADD CONSTRAINT barber_schedule_appointment_detail_id_key UNIQUE (appointment_detail_id);


--
-- Name: barber_schedule barber_schedule_leave_request_id_key; Type: CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.barber_schedule
    ADD CONSTRAINT barber_schedule_leave_request_id_key UNIQUE (barber_leave_id);


--
-- Name: barber_schedule barber_schedule_pkey; Type: CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.barber_schedule
    ADD CONSTRAINT barber_schedule_pkey PRIMARY KEY (barber_schedule_id);


--
-- Name: barber_schedule barber_schedule_schedule_template_id_starts_at_key; Type: CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.barber_schedule
    ADD CONSTRAINT barber_schedule_schedule_template_id_starts_at_key UNIQUE (schedule_template_id, starts_at);


--
-- Name: barber_service barber_service_pkey; Type: CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.barber_service
    ADD CONSTRAINT barber_service_pkey PRIMARY KEY (barber_id, service_id);


--
-- Name: barber_specialty barber_specialty_pkey; Type: CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.barber_specialty
    ADD CONSTRAINT barber_specialty_pkey PRIMARY KEY (barber_id, specialty_id);


--
-- Name: booking_hold booking_hold_appointment_id_key; Type: CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.booking_hold
    ADD CONSTRAINT booking_hold_appointment_id_key UNIQUE (appointment_id);


--
-- Name: booking_hold booking_hold_pkey; Type: CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.booking_hold
    ADD CONSTRAINT booking_hold_pkey PRIMARY KEY (booking_hold_id);


--
-- Name: barber_schedule booking_no_overlap; Type: CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.barber_schedule
    ADD CONSTRAINT booking_no_overlap EXCLUDE USING gist (barber_id WITH =, tstzrange(starts_at, ends_at, '[)'::text) WITH &&) WHERE ((((type)::text = 'BOOKING'::text) AND ((status)::text = 'ACTIVE'::text)));


--
-- Name: branch_daily_roster branch_daily_roster_pkey; Type: CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.branch_daily_roster
    ADD CONSTRAINT branch_daily_roster_pkey PRIMARY KEY (branch_daily_roster_id);


--
-- Name: branch_opening_hour branch_opening_hour_pkey; Type: CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.branch_opening_hour
    ADD CONSTRAINT branch_opening_hour_pkey PRIMARY KEY (branch_opening_hour_id);


--
-- Name: branch branch_pkey; Type: CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.branch
    ADD CONSTRAINT branch_pkey PRIMARY KEY (branch_id);


--
-- Name: branch_schedule branch_schedule_pkey; Type: CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.branch_schedule
    ADD CONSTRAINT branch_schedule_pkey PRIMARY KEY (branch_schedule_id);


--
-- Name: certification certification_pkey; Type: CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.certification
    ADD CONSTRAINT certification_pkey PRIMARY KEY (certification_id);


--
-- Name: customer customer_pkey; Type: CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.customer
    ADD CONSTRAINT customer_pkey PRIMARY KEY (customer_id);


--
-- Name: customer_tier customer_tier_name_key; Type: CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.customer_tier
    ADD CONSTRAINT customer_tier_name_key UNIQUE (name);


--
-- Name: customer_tier customer_tier_pkey; Type: CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.customer_tier
    ADD CONSTRAINT customer_tier_pkey PRIMARY KEY (customer_tier_id);


--
-- Name: barber_leave leave_request_pkey; Type: CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.barber_leave
    ADD CONSTRAINT leave_request_pkey PRIMARY KEY (barber_leave_id);


--
-- Name: notification notification_idempotency_key_key; Type: CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.notification
    ADD CONSTRAINT notification_idempotency_key_key UNIQUE (idempotency_key);


--
-- Name: notification notification_pkey; Type: CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.notification
    ADD CONSTRAINT notification_pkey PRIMARY KEY (notification_id);


--
-- Name: password_reset_token password_reset_token_pkey; Type: CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.password_reset_token
    ADD CONSTRAINT password_reset_token_pkey PRIMARY KEY (password_reset_token_id);


--
-- Name: password_reset_token password_reset_token_token_hash_key; Type: CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.password_reset_token
    ADD CONSTRAINT password_reset_token_token_hash_key UNIQUE (token_hash);


--
-- Name: payment_allocation payment_allocation_pkey; Type: CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.payment_allocation
    ADD CONSTRAINT payment_allocation_pkey PRIMARY KEY (payment_id, appointment_service_id);


--
-- Name: payment payment_idempotency_key_key; Type: CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.payment
    ADD CONSTRAINT payment_idempotency_key_key UNIQUE (idempotency_key);


--
-- Name: payment payment_pkey; Type: CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.payment
    ADD CONSTRAINT payment_pkey PRIMARY KEY (payment_id);


--
-- Name: payment payment_transaction_reference_key; Type: CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.payment
    ADD CONSTRAINT payment_transaction_reference_key UNIQUE (transaction_reference);


--
-- Name: review review_appointment_detail_id_key; Type: CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.review
    ADD CONSTRAINT review_appointment_detail_id_key UNIQUE (appointment_detail_id);


--
-- Name: review review_pkey; Type: CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.review
    ADD CONSTRAINT review_pkey PRIMARY KEY (review_id);


--
-- Name: schedule_template schedule_template_pkey; Type: CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.schedule_template
    ADD CONSTRAINT schedule_template_pkey PRIMARY KEY (schedule_template_id);


--
-- Name: service_category service_category_name_key; Type: CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.service_category
    ADD CONSTRAINT service_category_name_key UNIQUE (name);


--
-- Name: service_category service_category_pkey; Type: CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.service_category
    ADD CONSTRAINT service_category_pkey PRIMARY KEY (service_category_id);


--
-- Name: service_combo_item service_combo_item_combo_service_id_child_service_id_key; Type: CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.service_combo_item
    ADD CONSTRAINT service_combo_item_combo_service_id_child_service_id_key UNIQUE (combo_service_id, child_service_id);


--
-- Name: service_combo_item service_combo_item_pkey; Type: CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.service_combo_item
    ADD CONSTRAINT service_combo_item_pkey PRIMARY KEY (combo_service_id, "position");


--
-- Name: service_level_price service_level_price_pkey; Type: CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.service_level_price
    ADD CONSTRAINT service_level_price_pkey PRIMARY KEY (service_level_price_id);


--
-- Name: service_level_price service_level_price_service_id_barber_level_id_key; Type: CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.service_level_price
    ADD CONSTRAINT service_level_price_service_id_barber_level_id_key UNIQUE (service_id, barber_level_id);


--
-- Name: service service_pkey; Type: CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.service
    ADD CONSTRAINT service_pkey PRIMARY KEY (service_id);


--
-- Name: service_stage_barber service_stage_barber_pkey; Type: CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.service_stage_barber
    ADD CONSTRAINT service_stage_barber_pkey PRIMARY KEY (service_stage_id, barber_id);


--
-- Name: service_stage service_stage_pkey; Type: CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.service_stage
    ADD CONSTRAINT service_stage_pkey PRIMARY KEY (service_stage_id);


--
-- Name: service_stage service_stage_service_id_sequence_order_key; Type: CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.service_stage
    ADD CONSTRAINT service_stage_service_id_sequence_order_key UNIQUE (service_id, sequence_order);


--
-- Name: specialty specialty_name_key; Type: CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.specialty
    ADD CONSTRAINT specialty_name_key UNIQUE (name);


--
-- Name: specialty specialty_pkey; Type: CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.specialty
    ADD CONSTRAINT specialty_pkey PRIMARY KEY (specialty_id);


--
-- Name: barber_pay_rate uq_barber_pay_rate_start; Type: CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.barber_pay_rate
    ADD CONSTRAINT uq_barber_pay_rate_start UNIQUE (barber_id, service_stage_id, effective_from);


--
-- Name: branch_daily_roster uq_branch_daily_roster; Type: CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.branch_daily_roster
    ADD CONSTRAINT uq_branch_daily_roster UNIQUE (branch_id, roster_date);


--
-- Name: idx_appointment_change_detail; Type: INDEX; Schema: barbershop; Owner: -
--

CREATE INDEX idx_appointment_change_detail ON barbershop.appointment_change_proposal USING btree (appointment_detail_id);


--
-- Name: idx_barber_commission_month; Type: INDEX; Schema: barbershop; Owner: -
--

CREATE INDEX idx_barber_commission_month ON barbershop.barber_commission USING btree (barber_id, earned_month);


--
-- Name: idx_barber_commission_payout_credit; Type: INDEX; Schema: barbershop; Owner: -
--

CREATE INDEX idx_barber_commission_payout_credit ON barbershop.barber_commission_payout USING btree (barber_commission_id);


--
-- Name: idx_barber_schedule_window; Type: INDEX; Schema: barbershop; Owner: -
--

CREATE INDEX idx_barber_schedule_window ON barbershop.barber_schedule USING btree (barber_id, starts_at, ends_at) WHERE ((status)::text = 'ACTIVE'::text);


--
-- Name: idx_booking_hold_expiry; Type: INDEX; Schema: barbershop; Owner: -
--

CREATE INDEX idx_booking_hold_expiry ON barbershop.booking_hold USING btree (expires_at) WHERE ((status)::text = 'WAITING'::text);


--
-- Name: idx_branch_opening_hour_effective; Type: INDEX; Schema: barbershop; Owner: -
--

CREATE INDEX idx_branch_opening_hour_effective ON barbershop.branch_opening_hour USING btree (branch_id, day_of_week, effective_from, effective_to) WHERE ((status)::text = 'ACTIVE'::text);


--
-- Name: idx_service_combo_item_child; Type: INDEX; Schema: barbershop; Owner: -
--

CREATE INDEX idx_service_combo_item_child ON barbershop.service_combo_item USING btree (child_service_id);


--
-- Name: ix_appointment_branch_status; Type: INDEX; Schema: barbershop; Owner: -
--

CREATE INDEX ix_appointment_branch_status ON barbershop.appointment USING btree (branch_id, status, created_at);


--
-- Name: ix_appointment_customer_date; Type: INDEX; Schema: barbershop; Owner: -
--

CREATE INDEX ix_appointment_customer_date ON barbershop.appointment USING btree (customer_id, created_at);


--
-- Name: ix_barber_schedule_availability; Type: INDEX; Schema: barbershop; Owner: -
--

CREATE INDEX ix_barber_schedule_availability ON barbershop.barber_schedule USING btree (barber_id, status, starts_at, ends_at);


--
-- Name: ix_branch_schedule_availability; Type: INDEX; Schema: barbershop; Owner: -
--

CREATE INDEX ix_branch_schedule_availability ON barbershop.branch_schedule USING btree (branch_id, status, starts_at, ends_at);


--
-- Name: ix_notification_queue; Type: INDEX; Schema: barbershop; Owner: -
--

CREATE INDEX ix_notification_queue ON barbershop.notification USING btree (status, scheduled_at);


--
-- Name: ix_payment_status_date; Type: INDEX; Schema: barbershop; Owner: -
--

CREATE INDEX ix_payment_status_date ON barbershop.payment USING btree (status, paid_at);


--
-- Name: ix_r02; Type: INDEX; Schema: barbershop; Owner: -
--

CREATE INDEX ix_r02 ON barbershop.customer USING btree (favorite_barber_id);


--
-- Name: ix_r03; Type: INDEX; Schema: barbershop; Owner: -
--

CREATE INDEX ix_r03 ON barbershop.customer USING btree (customer_tier_id);


--
-- Name: ix_r05; Type: INDEX; Schema: barbershop; Owner: -
--

CREATE INDEX ix_r05 ON barbershop.password_reset_token USING btree (account_id);


--
-- Name: ix_r06; Type: INDEX; Schema: barbershop; Owner: -
--

CREATE INDEX ix_r06 ON barbershop.branch_schedule USING btree (branch_id);


--
-- Name: ix_r08; Type: INDEX; Schema: barbershop; Owner: -
--

CREATE INDEX ix_r08 ON barbershop.barber USING btree (branch_id);


--
-- Name: ix_r09; Type: INDEX; Schema: barbershop; Owner: -
--

CREATE INDEX ix_r09 ON barbershop.barber USING btree (barber_level_id);


--
-- Name: ix_r10; Type: INDEX; Schema: barbershop; Owner: -
--

CREATE INDEX ix_r10 ON barbershop.schedule_template USING btree (barber_id);


--
-- Name: ix_r11; Type: INDEX; Schema: barbershop; Owner: -
--

CREATE INDEX ix_r11 ON barbershop.barber_leave USING btree (barber_id);


--
-- Name: ix_r12; Type: INDEX; Schema: barbershop; Owner: -
--

CREATE INDEX ix_r12 ON barbershop.barber_leave USING btree (reviewed_by);


--
-- Name: ix_r13; Type: INDEX; Schema: barbershop; Owner: -
--

CREATE INDEX ix_r13 ON barbershop.barber_schedule USING btree (barber_id);


--
-- Name: ix_r17; Type: INDEX; Schema: barbershop; Owner: -
--

CREATE INDEX ix_r17 ON barbershop.service USING btree (branch_id);


--
-- Name: ix_r18; Type: INDEX; Schema: barbershop; Owner: -
--

CREATE INDEX ix_r18 ON barbershop.service USING btree (service_category_id);


--
-- Name: ix_r21; Type: INDEX; Schema: barbershop; Owner: -
--

CREATE INDEX ix_r21 ON barbershop.barber_specialty USING btree (specialty_id);


--
-- Name: ix_r23; Type: INDEX; Schema: barbershop; Owner: -
--

CREATE INDEX ix_r23 ON barbershop.barber_service USING btree (service_id);


--
-- Name: ix_r25; Type: INDEX; Schema: barbershop; Owner: -
--

CREATE INDEX ix_r25 ON barbershop.service_level_price USING btree (barber_level_id);


--
-- Name: ix_r26; Type: INDEX; Schema: barbershop; Owner: -
--

CREATE INDEX ix_r26 ON barbershop.certification USING btree (barber_id);


--
-- Name: ix_r27; Type: INDEX; Schema: barbershop; Owner: -
--

CREATE INDEX ix_r27 ON barbershop.barber_portfolio USING btree (barber_id);


--
-- Name: ix_r28; Type: INDEX; Schema: barbershop; Owner: -
--

CREATE INDEX ix_r28 ON barbershop.appointment USING btree (customer_id);


--
-- Name: ix_r29; Type: INDEX; Schema: barbershop; Owner: -
--

CREATE INDEX ix_r29 ON barbershop.appointment USING btree (branch_id);


--
-- Name: ix_r31; Type: INDEX; Schema: barbershop; Owner: -
--

CREATE INDEX ix_r31 ON barbershop.appointment_service USING btree (service_id);


--
-- Name: ix_r32; Type: INDEX; Schema: barbershop; Owner: -
--

CREATE INDEX ix_r32 ON barbershop.appointment_service USING btree (pricing_barber_id);


--
-- Name: ix_r34; Type: INDEX; Schema: barbershop; Owner: -
--

CREATE INDEX ix_r34 ON barbershop.appointment_schedule USING btree (service_stage_id);


--
-- Name: ix_r35; Type: INDEX; Schema: barbershop; Owner: -
--

CREATE INDEX ix_r35 ON barbershop.appointment_detail USING btree (appointment_schedule_id);


--
-- Name: ix_r36; Type: INDEX; Schema: barbershop; Owner: -
--

CREATE INDEX ix_r36 ON barbershop.appointment_detail USING btree (barber_id);


--
-- Name: ix_r37; Type: INDEX; Schema: barbershop; Owner: -
--

CREATE INDEX ix_r37 ON barbershop.payment USING btree (appointment_id);


--
-- Name: ix_r38; Type: INDEX; Schema: barbershop; Owner: -
--

CREATE INDEX ix_r38 ON barbershop.payment USING btree (original_payment_id);


--
-- Name: ix_r40; Type: INDEX; Schema: barbershop; Owner: -
--

CREATE INDEX ix_r40 ON barbershop.payment_allocation USING btree (appointment_service_id);


--
-- Name: ix_r42; Type: INDEX; Schema: barbershop; Owner: -
--

CREATE INDEX ix_r42 ON barbershop.article USING btree (admin_id);


--
-- Name: ix_r44; Type: INDEX; Schema: barbershop; Owner: -
--

CREATE INDEX ix_r44 ON barbershop.article_service USING btree (service_id);


--
-- Name: ix_r45; Type: INDEX; Schema: barbershop; Owner: -
--

CREATE INDEX ix_r45 ON barbershop.notification USING btree (appointment_schedule_id);


--
-- Name: ix_review_status_date; Type: INDEX; Schema: barbershop; Owner: -
--

CREATE INDEX ix_review_status_date ON barbershop.review USING btree (status, created_at);


--
-- Name: ix_schedule_start_status; Type: INDEX; Schema: barbershop; Owner: -
--

CREATE INDEX ix_schedule_start_status ON barbershop.appointment_schedule USING btree (starts_at, status);


--
-- Name: account trg_updated_at; Type: TRIGGER; Schema: barbershop; Owner: -
--

CREATE TRIGGER trg_updated_at BEFORE UPDATE ON barbershop.account FOR EACH ROW EXECUTE FUNCTION barbershop.set_updated_at();


--
-- Name: admin trg_updated_at; Type: TRIGGER; Schema: barbershop; Owner: -
--

CREATE TRIGGER trg_updated_at BEFORE UPDATE ON barbershop.admin FOR EACH ROW EXECUTE FUNCTION barbershop.set_updated_at();


--
-- Name: appointment trg_updated_at; Type: TRIGGER; Schema: barbershop; Owner: -
--

CREATE TRIGGER trg_updated_at BEFORE UPDATE ON barbershop.appointment FOR EACH ROW EXECUTE FUNCTION barbershop.set_updated_at();


--
-- Name: appointment_detail trg_updated_at; Type: TRIGGER; Schema: barbershop; Owner: -
--

CREATE TRIGGER trg_updated_at BEFORE UPDATE ON barbershop.appointment_detail FOR EACH ROW EXECUTE FUNCTION barbershop.set_updated_at();


--
-- Name: appointment_schedule trg_updated_at; Type: TRIGGER; Schema: barbershop; Owner: -
--

CREATE TRIGGER trg_updated_at BEFORE UPDATE ON barbershop.appointment_schedule FOR EACH ROW EXECUTE FUNCTION barbershop.set_updated_at();


--
-- Name: appointment_service trg_updated_at; Type: TRIGGER; Schema: barbershop; Owner: -
--

CREATE TRIGGER trg_updated_at BEFORE UPDATE ON barbershop.appointment_service FOR EACH ROW EXECUTE FUNCTION barbershop.set_updated_at();


--
-- Name: article trg_updated_at; Type: TRIGGER; Schema: barbershop; Owner: -
--

CREATE TRIGGER trg_updated_at BEFORE UPDATE ON barbershop.article FOR EACH ROW EXECUTE FUNCTION barbershop.set_updated_at();


--
-- Name: badge_rule trg_updated_at; Type: TRIGGER; Schema: barbershop; Owner: -
--

CREATE TRIGGER trg_updated_at BEFORE UPDATE ON barbershop.badge_rule FOR EACH ROW EXECUTE FUNCTION barbershop.set_updated_at();


--
-- Name: barber trg_updated_at; Type: TRIGGER; Schema: barbershop; Owner: -
--

CREATE TRIGGER trg_updated_at BEFORE UPDATE ON barbershop.barber FOR EACH ROW EXECUTE FUNCTION barbershop.set_updated_at();


--
-- Name: barber_leave trg_updated_at; Type: TRIGGER; Schema: barbershop; Owner: -
--

CREATE TRIGGER trg_updated_at BEFORE UPDATE ON barbershop.barber_leave FOR EACH ROW EXECUTE FUNCTION barbershop.set_updated_at();


--
-- Name: barber_level trg_updated_at; Type: TRIGGER; Schema: barbershop; Owner: -
--

CREATE TRIGGER trg_updated_at BEFORE UPDATE ON barbershop.barber_level FOR EACH ROW EXECUTE FUNCTION barbershop.set_updated_at();


--
-- Name: barber_portfolio trg_updated_at; Type: TRIGGER; Schema: barbershop; Owner: -
--

CREATE TRIGGER trg_updated_at BEFORE UPDATE ON barbershop.barber_portfolio FOR EACH ROW EXECUTE FUNCTION barbershop.set_updated_at();


--
-- Name: barber_schedule trg_updated_at; Type: TRIGGER; Schema: barbershop; Owner: -
--

CREATE TRIGGER trg_updated_at BEFORE UPDATE ON barbershop.barber_schedule FOR EACH ROW EXECUTE FUNCTION barbershop.set_updated_at();


--
-- Name: branch trg_updated_at; Type: TRIGGER; Schema: barbershop; Owner: -
--

CREATE TRIGGER trg_updated_at BEFORE UPDATE ON barbershop.branch FOR EACH ROW EXECUTE FUNCTION barbershop.set_updated_at();


--
-- Name: branch_schedule trg_updated_at; Type: TRIGGER; Schema: barbershop; Owner: -
--

CREATE TRIGGER trg_updated_at BEFORE UPDATE ON barbershop.branch_schedule FOR EACH ROW EXECUTE FUNCTION barbershop.set_updated_at();


--
-- Name: certification trg_updated_at; Type: TRIGGER; Schema: barbershop; Owner: -
--

CREATE TRIGGER trg_updated_at BEFORE UPDATE ON barbershop.certification FOR EACH ROW EXECUTE FUNCTION barbershop.set_updated_at();


--
-- Name: customer trg_updated_at; Type: TRIGGER; Schema: barbershop; Owner: -
--

CREATE TRIGGER trg_updated_at BEFORE UPDATE ON barbershop.customer FOR EACH ROW EXECUTE FUNCTION barbershop.set_updated_at();


--
-- Name: customer_tier trg_updated_at; Type: TRIGGER; Schema: barbershop; Owner: -
--

CREATE TRIGGER trg_updated_at BEFORE UPDATE ON barbershop.customer_tier FOR EACH ROW EXECUTE FUNCTION barbershop.set_updated_at();


--
-- Name: notification trg_updated_at; Type: TRIGGER; Schema: barbershop; Owner: -
--

CREATE TRIGGER trg_updated_at BEFORE UPDATE ON barbershop.notification FOR EACH ROW EXECUTE FUNCTION barbershop.set_updated_at();


--
-- Name: password_reset_token trg_updated_at; Type: TRIGGER; Schema: barbershop; Owner: -
--

CREATE TRIGGER trg_updated_at BEFORE UPDATE ON barbershop.password_reset_token FOR EACH ROW EXECUTE FUNCTION barbershop.set_updated_at();


--
-- Name: payment trg_updated_at; Type: TRIGGER; Schema: barbershop; Owner: -
--

CREATE TRIGGER trg_updated_at BEFORE UPDATE ON barbershop.payment FOR EACH ROW EXECUTE FUNCTION barbershop.set_updated_at();


--
-- Name: review trg_updated_at; Type: TRIGGER; Schema: barbershop; Owner: -
--

CREATE TRIGGER trg_updated_at BEFORE UPDATE ON barbershop.review FOR EACH ROW EXECUTE FUNCTION barbershop.set_updated_at();


--
-- Name: schedule_template trg_updated_at; Type: TRIGGER; Schema: barbershop; Owner: -
--

CREATE TRIGGER trg_updated_at BEFORE UPDATE ON barbershop.schedule_template FOR EACH ROW EXECUTE FUNCTION barbershop.set_updated_at();


--
-- Name: service trg_updated_at; Type: TRIGGER; Schema: barbershop; Owner: -
--

CREATE TRIGGER trg_updated_at BEFORE UPDATE ON barbershop.service FOR EACH ROW EXECUTE FUNCTION barbershop.set_updated_at();


--
-- Name: service_category trg_updated_at; Type: TRIGGER; Schema: barbershop; Owner: -
--

CREATE TRIGGER trg_updated_at BEFORE UPDATE ON barbershop.service_category FOR EACH ROW EXECUTE FUNCTION barbershop.set_updated_at();


--
-- Name: service_level_price trg_updated_at; Type: TRIGGER; Schema: barbershop; Owner: -
--

CREATE TRIGGER trg_updated_at BEFORE UPDATE ON barbershop.service_level_price FOR EACH ROW EXECUTE FUNCTION barbershop.set_updated_at();


--
-- Name: service_stage trg_updated_at; Type: TRIGGER; Schema: barbershop; Owner: -
--

CREATE TRIGGER trg_updated_at BEFORE UPDATE ON barbershop.service_stage FOR EACH ROW EXECUTE FUNCTION barbershop.set_updated_at();


--
-- Name: specialty trg_updated_at; Type: TRIGGER; Schema: barbershop; Owner: -
--

CREATE TRIGGER trg_updated_at BEFORE UPDATE ON barbershop.specialty FOR EACH ROW EXECUTE FUNCTION barbershop.set_updated_at();


--
-- Name: appointment_change_proposal appointment_change_proposal_appointment_detail_id_fkey; Type: FK CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.appointment_change_proposal
    ADD CONSTRAINT appointment_change_proposal_appointment_detail_id_fkey FOREIGN KEY (appointment_detail_id) REFERENCES barbershop.appointment_detail(appointment_detail_id);


--
-- Name: appointment_change_proposal appointment_change_proposal_original_barber_id_fkey; Type: FK CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.appointment_change_proposal
    ADD CONSTRAINT appointment_change_proposal_original_barber_id_fkey FOREIGN KEY (original_barber_id) REFERENCES barbershop.barber(barber_id);


--
-- Name: appointment_change_proposal appointment_change_proposal_proposed_barber_id_fkey; Type: FK CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.appointment_change_proposal
    ADD CONSTRAINT appointment_change_proposal_proposed_barber_id_fkey FOREIGN KEY (proposed_barber_id) REFERENCES barbershop.barber(barber_id);


--
-- Name: barber_commission barber_commission_appointment_detail_id_fkey; Type: FK CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.barber_commission
    ADD CONSTRAINT barber_commission_appointment_detail_id_fkey FOREIGN KEY (appointment_detail_id) REFERENCES barbershop.appointment_detail(appointment_detail_id);


--
-- Name: barber_commission barber_commission_appointment_service_id_fkey; Type: FK CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.barber_commission
    ADD CONSTRAINT barber_commission_appointment_service_id_fkey FOREIGN KEY (appointment_service_id) REFERENCES barbershop.appointment_service(appointment_service_id);


--
-- Name: barber_commission barber_commission_barber_id_fkey; Type: FK CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.barber_commission
    ADD CONSTRAINT barber_commission_barber_id_fkey FOREIGN KEY (barber_id) REFERENCES barbershop.barber(barber_id);


--
-- Name: barber_commission_payout barber_commission_payout_admin_id_fkey; Type: FK CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.barber_commission_payout
    ADD CONSTRAINT barber_commission_payout_admin_id_fkey FOREIGN KEY (admin_id) REFERENCES barbershop.admin(admin_id);


--
-- Name: barber_commission_payout barber_commission_payout_barber_commission_id_fkey; Type: FK CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.barber_commission_payout
    ADD CONSTRAINT barber_commission_payout_barber_commission_id_fkey FOREIGN KEY (barber_commission_id) REFERENCES barbershop.barber_commission(barber_commission_id);


--
-- Name: barber_pay_rate barber_pay_rate_barber_id_fkey; Type: FK CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.barber_pay_rate
    ADD CONSTRAINT barber_pay_rate_barber_id_fkey FOREIGN KEY (barber_id) REFERENCES barbershop.barber(barber_id);


--
-- Name: barber_pay_rate barber_pay_rate_service_stage_id_fkey; Type: FK CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.barber_pay_rate
    ADD CONSTRAINT barber_pay_rate_service_stage_id_fkey FOREIGN KEY (service_stage_id) REFERENCES barbershop.service_stage(service_stage_id);


--
-- Name: booking_hold booking_hold_appointment_id_fkey; Type: FK CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.booking_hold
    ADD CONSTRAINT booking_hold_appointment_id_fkey FOREIGN KEY (appointment_id) REFERENCES barbershop.appointment(appointment_id) ON DELETE RESTRICT;


--
-- Name: branch_daily_roster branch_daily_roster_branch_id_fkey; Type: FK CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.branch_daily_roster
    ADD CONSTRAINT branch_daily_roster_branch_id_fkey FOREIGN KEY (branch_id) REFERENCES barbershop.branch(branch_id);


--
-- Name: branch_daily_roster branch_daily_roster_first_barber_id_fkey; Type: FK CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.branch_daily_roster
    ADD CONSTRAINT branch_daily_roster_first_barber_id_fkey FOREIGN KEY (first_barber_id) REFERENCES barbershop.barber(barber_id);


--
-- Name: branch_daily_roster branch_daily_roster_second_barber_id_fkey; Type: FK CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.branch_daily_roster
    ADD CONSTRAINT branch_daily_roster_second_barber_id_fkey FOREIGN KEY (second_barber_id) REFERENCES barbershop.barber(barber_id);


--
-- Name: branch_opening_hour branch_opening_hour_branch_id_fkey; Type: FK CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.branch_opening_hour
    ADD CONSTRAINT branch_opening_hour_branch_id_fkey FOREIGN KEY (branch_id) REFERENCES barbershop.branch(branch_id) ON DELETE RESTRICT;


--
-- Name: customer fk_r01; Type: FK CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.customer
    ADD CONSTRAINT fk_r01 FOREIGN KEY (customer_id) REFERENCES barbershop.account(account_id) ON DELETE RESTRICT;


--
-- Name: customer fk_r02; Type: FK CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.customer
    ADD CONSTRAINT fk_r02 FOREIGN KEY (favorite_barber_id) REFERENCES barbershop.barber(barber_id) ON DELETE RESTRICT;


--
-- Name: customer fk_r03; Type: FK CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.customer
    ADD CONSTRAINT fk_r03 FOREIGN KEY (customer_tier_id) REFERENCES barbershop.customer_tier(customer_tier_id) ON DELETE RESTRICT;


--
-- Name: admin fk_r04; Type: FK CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.admin
    ADD CONSTRAINT fk_r04 FOREIGN KEY (admin_id) REFERENCES barbershop.account(account_id) ON DELETE RESTRICT;


--
-- Name: password_reset_token fk_r05; Type: FK CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.password_reset_token
    ADD CONSTRAINT fk_r05 FOREIGN KEY (account_id) REFERENCES barbershop.account(account_id) ON DELETE RESTRICT;


--
-- Name: branch_schedule fk_r06; Type: FK CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.branch_schedule
    ADD CONSTRAINT fk_r06 FOREIGN KEY (branch_id) REFERENCES barbershop.branch(branch_id) ON DELETE RESTRICT;


--
-- Name: barber fk_r07; Type: FK CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.barber
    ADD CONSTRAINT fk_r07 FOREIGN KEY (barber_id) REFERENCES barbershop.account(account_id) ON DELETE RESTRICT;


--
-- Name: barber fk_r08; Type: FK CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.barber
    ADD CONSTRAINT fk_r08 FOREIGN KEY (branch_id) REFERENCES barbershop.branch(branch_id) ON DELETE RESTRICT;


--
-- Name: barber fk_r09; Type: FK CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.barber
    ADD CONSTRAINT fk_r09 FOREIGN KEY (barber_level_id) REFERENCES barbershop.barber_level(barber_level_id) ON DELETE RESTRICT;


--
-- Name: schedule_template fk_r10; Type: FK CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.schedule_template
    ADD CONSTRAINT fk_r10 FOREIGN KEY (barber_id) REFERENCES barbershop.barber(barber_id) ON DELETE RESTRICT;


--
-- Name: barber_leave fk_r11; Type: FK CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.barber_leave
    ADD CONSTRAINT fk_r11 FOREIGN KEY (barber_id) REFERENCES barbershop.barber(barber_id) ON DELETE RESTRICT;


--
-- Name: barber_leave fk_r12; Type: FK CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.barber_leave
    ADD CONSTRAINT fk_r12 FOREIGN KEY (reviewed_by) REFERENCES barbershop.admin(admin_id) ON DELETE RESTRICT;


--
-- Name: barber_schedule fk_r13; Type: FK CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.barber_schedule
    ADD CONSTRAINT fk_r13 FOREIGN KEY (barber_id) REFERENCES barbershop.barber(barber_id) ON DELETE RESTRICT;


--
-- Name: barber_schedule fk_r14; Type: FK CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.barber_schedule
    ADD CONSTRAINT fk_r14 FOREIGN KEY (appointment_detail_id) REFERENCES barbershop.appointment_detail(appointment_detail_id) ON DELETE RESTRICT;


--
-- Name: barber_schedule fk_r15; Type: FK CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.barber_schedule
    ADD CONSTRAINT fk_r15 FOREIGN KEY (schedule_template_id) REFERENCES barbershop.schedule_template(schedule_template_id) ON DELETE RESTRICT;


--
-- Name: barber_schedule fk_r16; Type: FK CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.barber_schedule
    ADD CONSTRAINT fk_r16 FOREIGN KEY (barber_leave_id) REFERENCES barbershop.barber_leave(barber_leave_id) ON DELETE RESTRICT;


--
-- Name: service fk_r17; Type: FK CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.service
    ADD CONSTRAINT fk_r17 FOREIGN KEY (branch_id) REFERENCES barbershop.branch(branch_id) ON DELETE RESTRICT;


--
-- Name: service fk_r18; Type: FK CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.service
    ADD CONSTRAINT fk_r18 FOREIGN KEY (service_category_id) REFERENCES barbershop.service_category(service_category_id) ON DELETE RESTRICT;


--
-- Name: service_stage fk_r19; Type: FK CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.service_stage
    ADD CONSTRAINT fk_r19 FOREIGN KEY (service_id) REFERENCES barbershop.service(service_id) ON DELETE RESTRICT;


--
-- Name: barber_specialty fk_r20; Type: FK CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.barber_specialty
    ADD CONSTRAINT fk_r20 FOREIGN KEY (barber_id) REFERENCES barbershop.barber(barber_id) ON DELETE RESTRICT;


--
-- Name: barber_specialty fk_r21; Type: FK CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.barber_specialty
    ADD CONSTRAINT fk_r21 FOREIGN KEY (specialty_id) REFERENCES barbershop.specialty(specialty_id) ON DELETE RESTRICT;


--
-- Name: barber_service fk_r22; Type: FK CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.barber_service
    ADD CONSTRAINT fk_r22 FOREIGN KEY (barber_id) REFERENCES barbershop.barber(barber_id) ON DELETE RESTRICT;


--
-- Name: barber_service fk_r23; Type: FK CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.barber_service
    ADD CONSTRAINT fk_r23 FOREIGN KEY (service_id) REFERENCES barbershop.service(service_id) ON DELETE RESTRICT;


--
-- Name: service_level_price fk_r24; Type: FK CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.service_level_price
    ADD CONSTRAINT fk_r24 FOREIGN KEY (service_id) REFERENCES barbershop.service(service_id) ON DELETE RESTRICT;


--
-- Name: service_level_price fk_r25; Type: FK CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.service_level_price
    ADD CONSTRAINT fk_r25 FOREIGN KEY (barber_level_id) REFERENCES barbershop.barber_level(barber_level_id) ON DELETE RESTRICT;


--
-- Name: certification fk_r26; Type: FK CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.certification
    ADD CONSTRAINT fk_r26 FOREIGN KEY (barber_id) REFERENCES barbershop.barber(barber_id) ON DELETE RESTRICT;


--
-- Name: barber_portfolio fk_r27; Type: FK CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.barber_portfolio
    ADD CONSTRAINT fk_r27 FOREIGN KEY (barber_id) REFERENCES barbershop.barber(barber_id) ON DELETE RESTRICT;


--
-- Name: appointment fk_r28; Type: FK CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.appointment
    ADD CONSTRAINT fk_r28 FOREIGN KEY (customer_id) REFERENCES barbershop.customer(customer_id) ON DELETE RESTRICT;


--
-- Name: appointment fk_r29; Type: FK CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.appointment
    ADD CONSTRAINT fk_r29 FOREIGN KEY (branch_id) REFERENCES barbershop.branch(branch_id) ON DELETE RESTRICT;


--
-- Name: appointment_service fk_r30; Type: FK CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.appointment_service
    ADD CONSTRAINT fk_r30 FOREIGN KEY (appointment_id) REFERENCES barbershop.appointment(appointment_id) ON DELETE RESTRICT;


--
-- Name: appointment_service fk_r31; Type: FK CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.appointment_service
    ADD CONSTRAINT fk_r31 FOREIGN KEY (service_id) REFERENCES barbershop.service(service_id) ON DELETE RESTRICT;


--
-- Name: appointment_service fk_r32; Type: FK CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.appointment_service
    ADD CONSTRAINT fk_r32 FOREIGN KEY (pricing_barber_id) REFERENCES barbershop.barber(barber_id) ON DELETE RESTRICT;


--
-- Name: appointment_schedule fk_r33; Type: FK CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.appointment_schedule
    ADD CONSTRAINT fk_r33 FOREIGN KEY (appointment_service_id) REFERENCES barbershop.appointment_service(appointment_service_id) ON DELETE RESTRICT;


--
-- Name: appointment_schedule fk_r34; Type: FK CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.appointment_schedule
    ADD CONSTRAINT fk_r34 FOREIGN KEY (service_stage_id) REFERENCES barbershop.service_stage(service_stage_id) ON DELETE RESTRICT;


--
-- Name: appointment_detail fk_r35; Type: FK CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.appointment_detail
    ADD CONSTRAINT fk_r35 FOREIGN KEY (appointment_schedule_id) REFERENCES barbershop.appointment_schedule(appointment_schedule_id) ON DELETE RESTRICT;


--
-- Name: appointment_detail fk_r36; Type: FK CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.appointment_detail
    ADD CONSTRAINT fk_r36 FOREIGN KEY (barber_id) REFERENCES barbershop.barber(barber_id) ON DELETE RESTRICT;


--
-- Name: payment fk_r37; Type: FK CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.payment
    ADD CONSTRAINT fk_r37 FOREIGN KEY (appointment_id) REFERENCES barbershop.appointment(appointment_id) ON DELETE RESTRICT;


--
-- Name: payment fk_r38; Type: FK CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.payment
    ADD CONSTRAINT fk_r38 FOREIGN KEY (original_payment_id) REFERENCES barbershop.payment(payment_id) ON DELETE RESTRICT;


--
-- Name: payment_allocation fk_r39; Type: FK CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.payment_allocation
    ADD CONSTRAINT fk_r39 FOREIGN KEY (payment_id) REFERENCES barbershop.payment(payment_id) ON DELETE RESTRICT;


--
-- Name: payment_allocation fk_r40; Type: FK CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.payment_allocation
    ADD CONSTRAINT fk_r40 FOREIGN KEY (appointment_service_id) REFERENCES barbershop.appointment_service(appointment_service_id) ON DELETE RESTRICT;


--
-- Name: review fk_r41; Type: FK CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.review
    ADD CONSTRAINT fk_r41 FOREIGN KEY (appointment_detail_id) REFERENCES barbershop.appointment_detail(appointment_detail_id) ON DELETE RESTRICT;


--
-- Name: article fk_r42; Type: FK CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.article
    ADD CONSTRAINT fk_r42 FOREIGN KEY (admin_id) REFERENCES barbershop.admin(admin_id) ON DELETE RESTRICT;


--
-- Name: article_service fk_r43; Type: FK CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.article_service
    ADD CONSTRAINT fk_r43 FOREIGN KEY (article_id) REFERENCES barbershop.article(article_id) ON DELETE RESTRICT;


--
-- Name: article_service fk_r44; Type: FK CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.article_service
    ADD CONSTRAINT fk_r44 FOREIGN KEY (service_id) REFERENCES barbershop.service(service_id) ON DELETE RESTRICT;


--
-- Name: notification fk_r45; Type: FK CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.notification
    ADD CONSTRAINT fk_r45 FOREIGN KEY (appointment_schedule_id) REFERENCES barbershop.appointment_schedule(appointment_schedule_id) ON DELETE RESTRICT;


--
-- Name: service_combo_item service_combo_item_child_service_id_fkey; Type: FK CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.service_combo_item
    ADD CONSTRAINT service_combo_item_child_service_id_fkey FOREIGN KEY (child_service_id) REFERENCES barbershop.service(service_id);


--
-- Name: service_combo_item service_combo_item_combo_service_id_fkey; Type: FK CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.service_combo_item
    ADD CONSTRAINT service_combo_item_combo_service_id_fkey FOREIGN KEY (combo_service_id) REFERENCES barbershop.service(service_id);


--
-- Name: service_stage_barber service_stage_barber_barber_id_fkey; Type: FK CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.service_stage_barber
    ADD CONSTRAINT service_stage_barber_barber_id_fkey FOREIGN KEY (barber_id) REFERENCES barbershop.barber(barber_id);


--
-- Name: service_stage_barber service_stage_barber_service_stage_id_fkey; Type: FK CONSTRAINT; Schema: barbershop; Owner: -
--

ALTER TABLE ONLY barbershop.service_stage_barber
    ADD CONSTRAINT service_stage_barber_service_stage_id_fkey FOREIGN KEY (service_stage_id) REFERENCES barbershop.service_stage(service_stage_id);


--
-- Name: account; Type: ROW SECURITY; Schema: barbershop; Owner: -
--

ALTER TABLE barbershop.account ENABLE ROW LEVEL SECURITY;

--
-- Name: admin; Type: ROW SECURITY; Schema: barbershop; Owner: -
--

ALTER TABLE barbershop.admin ENABLE ROW LEVEL SECURITY;

--
-- Name: appointment; Type: ROW SECURITY; Schema: barbershop; Owner: -
--

ALTER TABLE barbershop.appointment ENABLE ROW LEVEL SECURITY;

--
-- Name: appointment_change_proposal; Type: ROW SECURITY; Schema: barbershop; Owner: -
--

ALTER TABLE barbershop.appointment_change_proposal ENABLE ROW LEVEL SECURITY;

--
-- Name: appointment_detail; Type: ROW SECURITY; Schema: barbershop; Owner: -
--

ALTER TABLE barbershop.appointment_detail ENABLE ROW LEVEL SECURITY;

--
-- Name: appointment_schedule; Type: ROW SECURITY; Schema: barbershop; Owner: -
--

ALTER TABLE barbershop.appointment_schedule ENABLE ROW LEVEL SECURITY;

--
-- Name: appointment_service; Type: ROW SECURITY; Schema: barbershop; Owner: -
--

ALTER TABLE barbershop.appointment_service ENABLE ROW LEVEL SECURITY;

--
-- Name: article; Type: ROW SECURITY; Schema: barbershop; Owner: -
--

ALTER TABLE barbershop.article ENABLE ROW LEVEL SECURITY;

--
-- Name: article_service; Type: ROW SECURITY; Schema: barbershop; Owner: -
--

ALTER TABLE barbershop.article_service ENABLE ROW LEVEL SECURITY;

--
-- Name: badge_rule; Type: ROW SECURITY; Schema: barbershop; Owner: -
--

ALTER TABLE barbershop.badge_rule ENABLE ROW LEVEL SECURITY;

--
-- Name: barber; Type: ROW SECURITY; Schema: barbershop; Owner: -
--

ALTER TABLE barbershop.barber ENABLE ROW LEVEL SECURITY;

--
-- Name: barber_commission; Type: ROW SECURITY; Schema: barbershop; Owner: -
--

ALTER TABLE barbershop.barber_commission ENABLE ROW LEVEL SECURITY;

--
-- Name: barber_commission_payout; Type: ROW SECURITY; Schema: barbershop; Owner: -
--

ALTER TABLE barbershop.barber_commission_payout ENABLE ROW LEVEL SECURITY;

--
-- Name: barber_leave; Type: ROW SECURITY; Schema: barbershop; Owner: -
--

ALTER TABLE barbershop.barber_leave ENABLE ROW LEVEL SECURITY;

--
-- Name: barber_level; Type: ROW SECURITY; Schema: barbershop; Owner: -
--

ALTER TABLE barbershop.barber_level ENABLE ROW LEVEL SECURITY;

--
-- Name: barber_pay_rate; Type: ROW SECURITY; Schema: barbershop; Owner: -
--

ALTER TABLE barbershop.barber_pay_rate ENABLE ROW LEVEL SECURITY;

--
-- Name: barber_portfolio; Type: ROW SECURITY; Schema: barbershop; Owner: -
--

ALTER TABLE barbershop.barber_portfolio ENABLE ROW LEVEL SECURITY;

--
-- Name: barber_schedule; Type: ROW SECURITY; Schema: barbershop; Owner: -
--

ALTER TABLE barbershop.barber_schedule ENABLE ROW LEVEL SECURITY;

--
-- Name: barber_service; Type: ROW SECURITY; Schema: barbershop; Owner: -
--

ALTER TABLE barbershop.barber_service ENABLE ROW LEVEL SECURITY;

--
-- Name: barber_specialty; Type: ROW SECURITY; Schema: barbershop; Owner: -
--

ALTER TABLE barbershop.barber_specialty ENABLE ROW LEVEL SECURITY;

--
-- Name: booking_hold; Type: ROW SECURITY; Schema: barbershop; Owner: -
--

ALTER TABLE barbershop.booking_hold ENABLE ROW LEVEL SECURITY;

--
-- Name: branch; Type: ROW SECURITY; Schema: barbershop; Owner: -
--

ALTER TABLE barbershop.branch ENABLE ROW LEVEL SECURITY;

--
-- Name: branch_daily_roster; Type: ROW SECURITY; Schema: barbershop; Owner: -
--

ALTER TABLE barbershop.branch_daily_roster ENABLE ROW LEVEL SECURITY;

--
-- Name: branch_opening_hour; Type: ROW SECURITY; Schema: barbershop; Owner: -
--

ALTER TABLE barbershop.branch_opening_hour ENABLE ROW LEVEL SECURITY;

--
-- Name: branch_schedule; Type: ROW SECURITY; Schema: barbershop; Owner: -
--

ALTER TABLE barbershop.branch_schedule ENABLE ROW LEVEL SECURITY;

--
-- Name: certification; Type: ROW SECURITY; Schema: barbershop; Owner: -
--

ALTER TABLE barbershop.certification ENABLE ROW LEVEL SECURITY;

--
-- Name: customer; Type: ROW SECURITY; Schema: barbershop; Owner: -
--

ALTER TABLE barbershop.customer ENABLE ROW LEVEL SECURITY;

--
-- Name: customer_tier; Type: ROW SECURITY; Schema: barbershop; Owner: -
--

ALTER TABLE barbershop.customer_tier ENABLE ROW LEVEL SECURITY;

--
-- Name: notification; Type: ROW SECURITY; Schema: barbershop; Owner: -
--

ALTER TABLE barbershop.notification ENABLE ROW LEVEL SECURITY;

--
-- Name: password_reset_token; Type: ROW SECURITY; Schema: barbershop; Owner: -
--

ALTER TABLE barbershop.password_reset_token ENABLE ROW LEVEL SECURITY;

--
-- Name: payment; Type: ROW SECURITY; Schema: barbershop; Owner: -
--

ALTER TABLE barbershop.payment ENABLE ROW LEVEL SECURITY;

--
-- Name: payment_allocation; Type: ROW SECURITY; Schema: barbershop; Owner: -
--

ALTER TABLE barbershop.payment_allocation ENABLE ROW LEVEL SECURITY;

--
-- Name: review; Type: ROW SECURITY; Schema: barbershop; Owner: -
--

ALTER TABLE barbershop.review ENABLE ROW LEVEL SECURITY;

--
-- Name: schedule_template; Type: ROW SECURITY; Schema: barbershop; Owner: -
--

ALTER TABLE barbershop.schedule_template ENABLE ROW LEVEL SECURITY;

--
-- Name: service; Type: ROW SECURITY; Schema: barbershop; Owner: -
--

ALTER TABLE barbershop.service ENABLE ROW LEVEL SECURITY;

--
-- Name: service_category; Type: ROW SECURITY; Schema: barbershop; Owner: -
--

ALTER TABLE barbershop.service_category ENABLE ROW LEVEL SECURITY;

--
-- Name: service_combo_item; Type: ROW SECURITY; Schema: barbershop; Owner: -
--

ALTER TABLE barbershop.service_combo_item ENABLE ROW LEVEL SECURITY;

--
-- Name: service_level_price; Type: ROW SECURITY; Schema: barbershop; Owner: -
--

ALTER TABLE barbershop.service_level_price ENABLE ROW LEVEL SECURITY;

--
-- Name: service_stage; Type: ROW SECURITY; Schema: barbershop; Owner: -
--

ALTER TABLE barbershop.service_stage ENABLE ROW LEVEL SECURITY;

--
-- Name: service_stage_barber; Type: ROW SECURITY; Schema: barbershop; Owner: -
--

ALTER TABLE barbershop.service_stage_barber ENABLE ROW LEVEL SECURITY;

--
-- Name: specialty; Type: ROW SECURITY; Schema: barbershop; Owner: -
--

ALTER TABLE barbershop.specialty ENABLE ROW LEVEL SECURITY;

--
-- PostgreSQL database dump complete
--


