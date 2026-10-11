import { serve } from "https://deno.land/std@0.168.0/http/server.ts";
import { createClient } from "https://esm.sh/@supabase/supabase-js@2";

// Configure CORS headers for the Edge Function
const corsHeaders = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers": "authorization, x-client-info, apikey, content-type",
};

// Rate Limit Constants
const MAX_REQUESTS_PER_HOUR = 15;
const PROMPT_MAX_LENGTH = 1000;

serve(async (req) => {
  // 1. Handle CORS Preflight
  if (req.method === "OPTIONS") {
    return new Response("ok", { headers: corsHeaders });
  }

  try {
    // 2. Enforce POST Method
    if (req.method !== "POST") {
      return new Response(JSON.stringify({ error: "Method not allowed" }), {
        status: 405,
        headers: { ...corsHeaders, "Content-Type": "application/json" },
      });
    }

    // 3. Extract and Validate Supabase JWT
    const authHeader = req.headers.get("Authorization");
    if (!authHeader) {
      return new Response(JSON.stringify({ error: "Missing authorization header" }), {
        status: 401,
        headers: { ...corsHeaders, "Content-Type": "application/json" },
      });
    }

    // Initialize an admin client to execute secure RPC calls bypassing RLS
    const supabaseAdmin = createClient(
      Deno.env.get("SUPABASE_URL") ?? "",
      Deno.env.get("SUPABASE_SERVICE_ROLE_KEY") ?? ""
    );

    // Validate the user's JWT
    const token = authHeader.replace("Bearer ", "");
    const { data: { user }, error: authError } = await supabaseAdmin.auth.getUser(token);

    if (authError || !user) {
      return new Response(JSON.stringify({ error: "Invalid or expired token" }), {
        status: 401,
        headers: { ...corsHeaders, "Content-Type": "application/json" },
      });
    }

    // 4. Input Validation
    let requestBody;
    try {
      requestBody = await req.json();
    } catch {
      return new Response(JSON.stringify({ error: "Invalid JSON body" }), {
        status: 400,
        headers: { ...corsHeaders, "Content-Type": "application/json" },
      });
    }

    const { prompt } = requestBody;

    if (!prompt || typeof prompt !== "string" || prompt.trim() === "") {
      return new Response(JSON.stringify({ error: "Prompt is required and must be a non-empty string" }), {
        status: 400,
        headers: { ...corsHeaders, "Content-Type": "application/json" },
      });
    }

    if (prompt.length > PROMPT_MAX_LENGTH) {
      return new Response(JSON.stringify({ error: `Prompt exceeds maximum length of ${PROMPT_MAX_LENGTH} characters` }), {
        status: 400,
        headers: { ...corsHeaders, "Content-Type": "application/json" },
      });
    }

    // 5. Enforce Persistent Rate Limiting (Atomic RPC)
    const { data: usageCount, error: rpcError } = await supabaseAdmin.rpc("increment_ai_rate_limit", {
      p_user_id: user.id
    });

    if (rpcError) {
      console.error(`Rate limit DB error for user ${user.id}`); // Safe log, no secrets
      return new Response(JSON.stringify({ error: "Internal server error" }), {
        status: 500,
        headers: { ...corsHeaders, "Content-Type": "application/json" },
      });
    }

    if (usageCount > MAX_REQUESTS_PER_HOUR) {
      return new Response(JSON.stringify({ error: "Rate limit exceeded. Please try again later." }), {
        status: 429,
        headers: { ...corsHeaders, "Content-Type": "application/json" },
      });
    }

    // 6. Fetch Provider Configuration
    const aiProviderUrl = Deno.env.get("AI_PROVIDER_URL");
    const aiProviderKey = Deno.env.get("AI_PROVIDER_KEY");
    const aiSystemPrompt = Deno.env.get("AI_SYSTEM_PROMPT") || "You are Raksha AI, a concise cybersecurity analyst.";

    if (!aiProviderUrl || !aiProviderKey) {
      console.error("Missing AI Provider Configuration in Edge Function Env Variables.");
      return new Response(JSON.stringify({ error: "AI service is currently unconfigured." }), {
        status: 503,
        headers: { ...corsHeaders, "Content-Type": "application/json" },
      });
    }

    // 7. Execute Dynamic Provider Request
    // This example uses a standard "OpenAI-compatible" payload structure, which is widely
    // supported by Hugging Face (via v1/chat/completions), OpenAI, and Mistral.
    const payload = {
      model: Deno.env.get("AI_MODEL_NAME") || "default-model",
      messages: [
        { role: "system", content: aiSystemPrompt },
        { role: "user", content: prompt }
      ],
      temperature: 0.3,
      max_tokens: 150
    };

    // Setup Timeout for AI Provider Call (8 seconds to prevent hanging)
    const controller = new AbortController();
    const timeout = setTimeout(() => { controller.abort(); }, 8000);

    let aiResponse;
    try {
      const fetchReq = await fetch(aiProviderUrl, {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
          "Authorization": `Bearer ${aiProviderKey}`
        },
        body: JSON.stringify(payload),
        signal: controller.signal
      });

      clearTimeout(timeout);

      if (!fetchReq.ok) {
        console.error(`Provider responded with status ${fetchReq.status}`);
        return new Response(JSON.stringify({ error: "AI provider is temporarily unavailable." }), {
          status: 502,
          headers: { ...corsHeaders, "Content-Type": "application/json" },
        });
      }

      aiResponse = await fetchReq.json();
    } catch (e) {
      clearTimeout(timeout);
      console.error("Fetch to AI Provider failed or timed out.");
      return new Response(JSON.stringify({ error: "Gateway timeout. AI provider took too long to respond." }), {
        status: 504,
        headers: { ...corsHeaders, "Content-Type": "application/json" },
      });
    }

    // 8. Safely Parse and Return Response
    // Attempt to parse standard OpenAI-compatible reply format
    let replyText = "Analysis resulted in empty content.";
    if (aiResponse.choices && aiResponse.choices.length > 0 && aiResponse.choices[0].message) {
      replyText = aiResponse.choices[0].message.content.trim();
    } else if (aiResponse.generated_text) {
        replyText = aiResponse.generated_text.trim();
    }

    return new Response(JSON.stringify({ reply: replyText }), {
      status: 200,
      headers: { ...corsHeaders, "Content-Type": "application/json" },
    });

  } catch (err) {
    console.error("Unhandled exception in chat-proxy.");
    return new Response(JSON.stringify({ error: "An unexpected internal error occurred." }), {
      status: 500,
      headers: { ...corsHeaders, "Content-Type": "application/json" },
    });
  }
});
