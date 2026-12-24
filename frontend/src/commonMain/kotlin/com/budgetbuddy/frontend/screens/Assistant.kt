package com.budgetbuddy.frontend.screens

/** Fixed: npx would run whatever is published last, with the token of the user. */
private const val MCP_REMOTE = "0.18.4"

/** Assistants with their own way to connect. [tokenName] is the name that is proposed for their token. */
enum class Assistant(
    val label: String,
    val tokenName: String,
) {
    CLAUDE_CODE("Claude Code", "Claude"),
    CLAUDE_DESKTOP("Claude Desktop", "Claude"),
    CODEX("Codex", "Codex"),

    /** Runs the model in the computer of the user. */
    LM_STUDIO("LM Studio", "LM Studio"),
    ;

    /** What the user copies to connect it to [url] with [token]. */
    fun setup(
        url: String,
        token: String,
    ): String =
        when (this) {
            CLAUDE_CODE -> {
                "claude mcp add --transport http budget-buddy $url --header \"Authorization: Bearer $token\""
            }

            CLAUDE_DESKTOP -> {
                """
                {
                  "mcpServers": {
                    "budget-buddy": {
                      "command": "npx",
                      "args": ["-y", "mcp-remote@$MCP_REMOTE", "$url", "--header", "Authorization:${'$'}{AUTH}"],
                      "env": { "AUTH": "Bearer $token" }
                    }
                  }
                }
                """.trimIndent()
            }

            LM_STUDIO -> {
                """
                {
                  "mcpServers": {
                    "budget-buddy": {
                      "url": "$url",
                      "headers": { "Authorization": "Bearer $token" }
                    }
                  }
                }
                """.trimIndent()
            }

            CODEX -> {
                """
                [mcp_servers.budget-buddy]
                url = "$url"
                http_headers = { "Authorization" = "Bearer $token" }
                """.trimIndent()
            }
        }
}
