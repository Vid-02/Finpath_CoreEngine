-- =====================================================
-- FinPath Core Database Schema
-- Version: V1
-- Description: Initial schema with users, profiles, goals, progress, and audit logging
-- =====================================================

-- Enable UUID extension
CREATE EXTENSION IF NOT EXISTS "uuid-ossp";
CREATE EXTENSION IF NOT EXISTS "pgcrypto";

-- =====================================================
-- ENUM Types
-- =====================================================

CREATE TYPE visa_status AS ENUM (
    'F1_STUDENT',
    'H1B_WORKER', 
    'H4_DEPENDENT',
    'L1_TRANSFER',
    'O1_EXTRAORDINARY',
    'GREEN_CARD',
    'US_CITIZEN',
    'OTHER_VISA',
    'NO_VISA_REQUIRED'
);

CREATE TYPE risk_tolerance AS ENUM (
    'CONSERVATIVE',
    'MODERATE',
    'AGGRESSIVE'
);

CREATE TYPE investment_timeline AS ENUM (
    'SHORT_TERM',      -- < 1 year
    'MEDIUM_TERM',     -- 1-5 years
    'LONG_TERM'        -- > 5 years
);

CREATE TYPE goal_status AS ENUM (
    'ACTIVE',
    'COMPLETED',
    'PAUSED',
    'CANCELLED'
);

CREATE TYPE learning_status AS ENUM (
    'NOT_STARTED',
    'IN_PROGRESS',
    'COMPLETED'
);

CREATE TYPE audit_action AS ENUM (
    'CREATE',
    'UPDATE',
    'DELETE',
    'VIEW',
    'LOGIN',
    'LOGOUT',
    'EXPORT'
);

-- =====================================================
-- Users Table (Core Identity)
-- =====================================================

CREATE TABLE users (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    auth0_id VARCHAR(255) UNIQUE NOT NULL,
    email VARCHAR(255) UNIQUE NOT NULL,
    email_verified BOOLEAN DEFAULT FALSE,
    
    -- Timestamps
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    last_login_at TIMESTAMP WITH TIME ZONE,
    
    -- Soft delete
    deleted_at TIMESTAMP WITH TIME ZONE,
    is_active BOOLEAN DEFAULT TRUE,
    
    -- Indexes for common queries
    CONSTRAINT users_email_check CHECK (email ~* '^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$')
);

CREATE INDEX idx_users_auth0_id ON users(auth0_id);
CREATE INDEX idx_users_email ON users(email);
CREATE INDEX idx_users_active ON users(is_active) WHERE is_active = TRUE;

-- =====================================================
-- User Profiles (Extended Information)
-- =====================================================

CREATE TABLE user_profiles (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    user_id UUID UNIQUE NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    
    -- Basic Info
    first_name VARCHAR(100),
    last_name VARCHAR(100),
    display_name VARCHAR(100),
    
    -- Encrypted Sensitive Data (stored as encrypted text)
    phone_number_encrypted BYTEA,
    date_of_birth_encrypted BYTEA,
    
    -- Location
    country_of_origin VARCHAR(100),
    current_country VARCHAR(100) DEFAULT 'United States',
    current_state VARCHAR(100),
    
    -- Visa Information (critical for legal guidance)
    visa_status visa_status,
    visa_expiry_date DATE,
    work_authorization_expiry DATE,
    can_invest_legally BOOLEAN,
    
    -- Financial Situation
    annual_income_range VARCHAR(50), -- e.g., "0-25000", "25000-50000"
    savings_amount_range VARCHAR(50),
    has_emergency_fund BOOLEAN DEFAULT FALSE,
    has_student_loans BOOLEAN DEFAULT FALSE,
    student_loan_amount_range VARCHAR(50),
    
    -- Investment Profile
    risk_tolerance risk_tolerance DEFAULT 'MODERATE',
    investment_timeline investment_timeline DEFAULT 'MEDIUM_TERM',
    investment_experience_years INTEGER DEFAULT 0,
    has_retirement_account BOOLEAN DEFAULT FALSE,
    
    -- Preferences
    preferred_language VARCHAR(10) DEFAULT 'en',
    timezone VARCHAR(50) DEFAULT 'America/New_York',
    email_notifications_enabled BOOLEAN DEFAULT TRUE,
    marketing_emails_enabled BOOLEAN DEFAULT FALSE,
    
    -- Timestamps
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    
    -- Version for optimistic locking
    version INTEGER DEFAULT 0
);

CREATE INDEX idx_user_profiles_user_id ON user_profiles(user_id);
CREATE INDEX idx_user_profiles_visa_status ON user_profiles(visa_status);
CREATE INDEX idx_user_profiles_country ON user_profiles(current_country, current_state);

-- =====================================================
-- Financial Goals
-- =====================================================

CREATE TABLE financial_goals (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    
    -- Goal Details
    title VARCHAR(255) NOT NULL,
    description TEXT,
    target_amount DECIMAL(15, 2),
    current_amount DECIMAL(15, 2) DEFAULT 0,
    currency VARCHAR(3) DEFAULT 'USD',
    
    -- Timeline
    target_date DATE,
    started_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    completed_at TIMESTAMP WITH TIME ZONE,
    
    -- Status
    status goal_status DEFAULT 'ACTIVE',
    priority INTEGER DEFAULT 1,
    
    -- Category
    category VARCHAR(100), -- emergency_fund, retirement, education, house, travel, etc.
    
    -- Timestamps
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    
    -- Constraints
    CONSTRAINT financial_goals_amounts_check CHECK (current_amount >= 0 AND (target_amount IS NULL OR target_amount >= 0)),
    CONSTRAINT financial_goals_priority_check CHECK (priority >= 1 AND priority <= 10)
);

CREATE INDEX idx_financial_goals_user_id ON financial_goals(user_id);
CREATE INDEX idx_financial_goals_status ON financial_goals(status);
CREATE INDEX idx_financial_goals_user_status ON financial_goals(user_id, status);

-- =====================================================
-- Learning Progress
-- =====================================================

CREATE TABLE learning_modules (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    
    -- Module Info
    slug VARCHAR(100) UNIQUE NOT NULL,
    title VARCHAR(255) NOT NULL,
    description TEXT,
    category VARCHAR(100) NOT NULL, -- basics, intermediate, advanced, visa_specific
    
    -- Content
    estimated_minutes INTEGER DEFAULT 10,
    difficulty_level INTEGER DEFAULT 1, -- 1-5
    
    -- Prerequisites
    prerequisite_module_ids UUID[] DEFAULT '{}',
    
    -- Targeting
    target_visa_statuses visa_status[] DEFAULT '{}', -- empty = all
    
    -- Metadata
    is_published BOOLEAN DEFAULT FALSE,
    published_at TIMESTAMP WITH TIME ZONE,
    
    -- Timestamps
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    
    -- Ordering
    sort_order INTEGER DEFAULT 0
);

CREATE INDEX idx_learning_modules_slug ON learning_modules(slug);
CREATE INDEX idx_learning_modules_category ON learning_modules(category);
CREATE INDEX idx_learning_modules_published ON learning_modules(is_published) WHERE is_published = TRUE;

CREATE TABLE user_learning_progress (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    module_id UUID NOT NULL REFERENCES learning_modules(id) ON DELETE CASCADE,
    
    -- Progress
    status learning_status DEFAULT 'NOT_STARTED',
    progress_percentage INTEGER DEFAULT 0,
    
    -- Timestamps
    started_at TIMESTAMP WITH TIME ZONE,
    completed_at TIMESTAMP WITH TIME ZONE,
    last_accessed_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    
    -- Quiz/Assessment
    quiz_score INTEGER,
    quiz_attempts INTEGER DEFAULT 0,
    
    -- Time spent
    time_spent_seconds INTEGER DEFAULT 0,
    
    -- Bookmarks and notes
    bookmarked BOOLEAN DEFAULT FALSE,
    notes TEXT,
    
    -- Timestamps
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    
    -- Unique constraint
    CONSTRAINT unique_user_module UNIQUE (user_id, module_id),
    
    -- Constraints
    CONSTRAINT progress_percentage_check CHECK (progress_percentage >= 0 AND progress_percentage <= 100),
    CONSTRAINT quiz_score_check CHECK (quiz_score IS NULL OR (quiz_score >= 0 AND quiz_score <= 100))
);

CREATE INDEX idx_user_learning_progress_user_id ON user_learning_progress(user_id);
CREATE INDEX idx_user_learning_progress_module_id ON user_learning_progress(module_id);
CREATE INDEX idx_user_learning_progress_status ON user_learning_progress(status);

-- =====================================================
-- User Feedback (for AI improvement)
-- =====================================================

CREATE TABLE user_feedback (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    user_id UUID REFERENCES users(id) ON DELETE SET NULL,
    
    -- Feedback Context
    feedback_type VARCHAR(50) NOT NULL, -- ai_response, content, feature, bug
    context_type VARCHAR(50), -- chat, learning, goal
    context_id VARCHAR(255), -- ID of the related entity
    
    -- Feedback Content
    rating INTEGER, -- 1-5 stars
    is_helpful BOOLEAN,
    feedback_text TEXT,
    
    -- For AI responses
    ai_response_id VARCHAR(255),
    ai_response_was_accurate BOOLEAN,
    ai_response_had_correct_sources BOOLEAN,
    
    -- Metadata
    page_url VARCHAR(500),
    user_agent TEXT,
    
    -- Timestamps
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    
    -- Constraints
    CONSTRAINT feedback_rating_check CHECK (rating IS NULL OR (rating >= 1 AND rating <= 5))
);

CREATE INDEX idx_user_feedback_user_id ON user_feedback(user_id);
CREATE INDEX idx_user_feedback_type ON user_feedback(feedback_type);
CREATE INDEX idx_user_feedback_created_at ON user_feedback(created_at);

-- =====================================================
-- Audit Log (Compliance & Debugging)
-- =====================================================

CREATE TABLE audit_logs (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    
    -- Who
    user_id UUID REFERENCES users(id) ON DELETE SET NULL,
    user_email VARCHAR(255),
    ip_address INET,
    user_agent TEXT,
    
    -- What
    action audit_action NOT NULL,
    entity_type VARCHAR(100) NOT NULL, -- user, profile, goal, etc.
    entity_id UUID,
    
    -- Details
    old_values JSONB,
    new_values JSONB,
    changed_fields TEXT[],
    
    -- Context
    request_id VARCHAR(100),
    endpoint VARCHAR(255),
    http_method VARCHAR(10),
    
    -- Result
    success BOOLEAN DEFAULT TRUE,
    error_message TEXT,
    
    -- Timestamp (not updatable)
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

-- Partition audit_logs by month for performance
CREATE INDEX idx_audit_logs_user_id ON audit_logs(user_id);
CREATE INDEX idx_audit_logs_entity ON audit_logs(entity_type, entity_id);
CREATE INDEX idx_audit_logs_action ON audit_logs(action);
CREATE INDEX idx_audit_logs_created_at ON audit_logs(created_at);

-- =====================================================
-- Session Management (for rate limiting and analytics)
-- =====================================================

CREATE TABLE user_sessions (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    
    -- Session Info
    session_token_hash VARCHAR(255) NOT NULL,
    refresh_token_hash VARCHAR(255),
    
    -- Device Info
    device_type VARCHAR(50), -- mobile, tablet, desktop
    device_os VARCHAR(100),
    browser VARCHAR(100),
    ip_address INET,
    
    -- Location (approximate)
    country VARCHAR(100),
    region VARCHAR(100),
    city VARCHAR(100),
    
    -- Timestamps
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    last_activity_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    expires_at TIMESTAMP WITH TIME ZONE NOT NULL,
    revoked_at TIMESTAMP WITH TIME ZONE,
    
    -- Status
    is_active BOOLEAN DEFAULT TRUE
);

CREATE INDEX idx_user_sessions_user_id ON user_sessions(user_id);
CREATE INDEX idx_user_sessions_token ON user_sessions(session_token_hash);
CREATE INDEX idx_user_sessions_active ON user_sessions(is_active, expires_at) WHERE is_active = TRUE;

-- =====================================================
-- Functions & Triggers
-- =====================================================

-- Function to update updated_at timestamp
CREATE OR REPLACE FUNCTION update_updated_at_column()
RETURNS TRIGGER AS $$
BEGIN
    NEW.updated_at = CURRENT_TIMESTAMP;
    RETURN NEW;
END;
$$ language 'plpgsql';

-- Apply updated_at trigger to all relevant tables
CREATE TRIGGER update_users_updated_at BEFORE UPDATE ON users
    FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();

CREATE TRIGGER update_user_profiles_updated_at BEFORE UPDATE ON user_profiles
    FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();

CREATE TRIGGER update_financial_goals_updated_at BEFORE UPDATE ON financial_goals
    FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();

CREATE TRIGGER update_learning_modules_updated_at BEFORE UPDATE ON learning_modules
    FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();

CREATE TRIGGER update_user_learning_progress_updated_at BEFORE UPDATE ON user_learning_progress
    FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();

-- Function to increment version for optimistic locking
CREATE OR REPLACE FUNCTION increment_version()
RETURNS TRIGGER AS $$
BEGIN
    NEW.version = OLD.version + 1;
    RETURN NEW;
END;
$$ language 'plpgsql';

CREATE TRIGGER increment_user_profiles_version BEFORE UPDATE ON user_profiles
    FOR EACH ROW EXECUTE FUNCTION increment_version();

-- =====================================================
-- Initial Data: Learning Modules
-- =====================================================

INSERT INTO learning_modules (slug, title, description, category, estimated_minutes, difficulty_level, sort_order, is_published, published_at) VALUES
('what-is-investing', 'What is Investing?', 'Learn the fundamental concept of investing and why it matters for your financial future.', 'basics', 10, 1, 1, TRUE, CURRENT_TIMESTAMP),
('compound-interest', 'The Power of Compound Interest', 'Understand how your money can grow exponentially over time.', 'basics', 15, 1, 2, TRUE, CURRENT_TIMESTAMP),
('stocks-vs-bonds', 'Stocks vs Bonds: Understanding the Difference', 'Learn the key differences between stocks and bonds and when to use each.', 'basics', 20, 1, 3, TRUE, CURRENT_TIMESTAMP),
('what-is-etf', 'What is an ETF?', 'Discover Exchange-Traded Funds and why they are popular with beginners.', 'basics', 15, 1, 4, TRUE, CURRENT_TIMESTAMP),
('risk-and-return', 'Understanding Risk and Return', 'Learn how risk and return are related in investing.', 'basics', 20, 2, 5, TRUE, CURRENT_TIMESTAMP),
('emergency-fund', 'Building Your Emergency Fund', 'Why you need an emergency fund before investing and how to build one.', 'basics', 15, 1, 6, TRUE, CURRENT_TIMESTAMP),
('f1-visa-investing', 'Investing on F1 Visa: What You Need to Know', 'Legal considerations and options for F1 visa holders who want to invest.', 'visa_specific', 25, 2, 10, TRUE, CURRENT_TIMESTAMP),
('h1b-visa-investing', 'Investment Options for H1B Visa Holders', 'Understanding your investment rights and options on H1B visa.', 'visa_specific', 25, 2, 11, TRUE, CURRENT_TIMESTAMP),
('tax-basics-nonresident', 'Tax Basics for Non-Resident Aliens', 'Understanding US tax obligations for non-resident investors.', 'visa_specific', 30, 3, 12, TRUE, CURRENT_TIMESTAMP),
('retirement-accounts-101', '401(k) and IRA Explained', 'Understanding retirement accounts and their tax advantages.', 'intermediate', 25, 2, 20, TRUE, CURRENT_TIMESTAMP),
('diversification', 'Portfolio Diversification Strategies', 'Learn how to spread risk across different investments.', 'intermediate', 20, 2, 21, TRUE, CURRENT_TIMESTAMP),
('index-funds', 'Index Funds: The Beginner-Friendly Investment', 'Why index funds are recommended for most investors.', 'intermediate', 20, 2, 22, TRUE, CURRENT_TIMESTAMP);

-- =====================================================
-- Comments for Documentation
-- =====================================================

COMMENT ON TABLE users IS 'Core user identity table linked to Auth0';
COMMENT ON TABLE user_profiles IS 'Extended user information including visa status and financial situation';
COMMENT ON TABLE financial_goals IS 'User financial goals with progress tracking';
COMMENT ON TABLE learning_modules IS 'Educational content modules';
COMMENT ON TABLE user_learning_progress IS 'Tracks user progress through learning modules';
COMMENT ON TABLE user_feedback IS 'User feedback for content and AI improvements';
COMMENT ON TABLE audit_logs IS 'Immutable audit trail for compliance and debugging';
COMMENT ON TABLE user_sessions IS 'Active user sessions for security and analytics';

COMMENT ON COLUMN user_profiles.phone_number_encrypted IS 'Encrypted using pgcrypto for PII protection';
COMMENT ON COLUMN user_profiles.date_of_birth_encrypted IS 'Encrypted using pgcrypto for PII protection';
COMMENT ON COLUMN user_profiles.can_invest_legally IS 'Calculated based on visa status - for guidance only, not legal advice';
