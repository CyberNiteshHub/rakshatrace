package com.rakshatrace.secure.core

import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.postgrest.Postgrest

object SupabaseClient {
    const val SUPABASE_URL = "https://geloyffpatiqyliicgbd.supabase.co"
    const val SUPABASE_ANON_KEY = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6ImdlbG95ZmZwYXRpcXlsaWljZ2JkIiwicm9sZSI6ImFub24iLCJpYXQiOjE3ODQ1NDIwMjYsImV4cCI6MjEwMDExODAyNn0.lo_cZZx4zT4Vph1crJJTq_Tr8YqLKJJIJ0PQZOEldg0"

    val client = createSupabaseClient(
        supabaseUrl = SUPABASE_URL,
        supabaseKey = SUPABASE_ANON_KEY
    ) {
        install(Auth)
        install(Postgrest)
    }
}
