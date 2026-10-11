-- Migration: AI Chatbot Persistent Rate Limiting

-- 1. Create table to track rate limits persistently per user
CREATE TABLE IF NOT EXISTS public.ai_rate_limits (
    user_id UUID PRIMARY KEY REFERENCES auth.users(id) ON DELETE CASCADE,
    request_count INT NOT NULL DEFAULT 0,
    last_reset TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

-- Protect table with Row Level Security (RLS) - completely hidden from public APIs
ALTER TABLE public.ai_rate_limits ENABLE ROW LEVEL SECURITY;

-- 2. Create atomic function to increment rate limit
-- This executes safely preventing race conditions for concurrent requests
CREATE OR REPLACE FUNCTION public.increment_ai_rate_limit(p_user_id UUID)
RETURNS INT
LANGUAGE plpgsql
SECURITY DEFINER -- Runs with elevated privileges to bypass RLS internally
AS $$
DECLARE
    current_count INT;
    v_last_reset TIMESTAMP WITH TIME ZONE;
BEGIN
    -- Lock the specific user's row for the duration of the transaction
    SELECT request_count, last_reset INTO current_count, v_last_reset
    FROM public.ai_rate_limits
    WHERE user_id = p_user_id
    FOR UPDATE;

    IF NOT FOUND THEN
        -- First time the user makes a request
        INSERT INTO public.ai_rate_limits (user_id, request_count, last_reset)
        VALUES (p_user_id, 1, NOW());
        RETURN 1;
    END IF;

    -- Check if the 1-hour window has expired
    IF v_last_reset < NOW() - INTERVAL '1 hour' THEN
        -- Reset window
        UPDATE public.ai_rate_limits
        SET request_count = 1, last_reset = NOW()
        WHERE user_id = p_user_id;
        RETURN 1;
    ELSE
        -- Increment count within the window
        UPDATE public.ai_rate_limits
        SET request_count = current_count + 1
        WHERE user_id = p_user_id;
        RETURN current_count + 1;
    END IF;
END;
$$;
