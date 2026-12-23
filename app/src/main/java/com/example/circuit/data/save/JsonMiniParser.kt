package com.example.circuit.data.save

fun safeJsonNumber(v: Double): Double = if (v.isNaN() || v.isInfinite()) 0.0 else v

fun encodeJsonString(value: String): String {
  val sb = StringBuilder(value.length + 4)
  sb.append('"')
  for (ch in value) {
    when (ch) {
      '"' -> sb.append("\\\"")
      '\\' -> sb.append("\\\\")
      '\b' -> sb.append("\\b")
      '\u000C' -> sb.append("\\f")
      '\n' -> sb.append("\\n")
      '\r' -> sb.append("\\r")
      '\t' -> sb.append("\\t")
      else -> {
        if (ch < ' ') {
          sb.append(String.format(java.util.Locale.US, "\\u%04x", ch.code))
        } else {
          sb.append(ch)
        }
      }
    }
  }
  sb.append('"')
  return sb.toString()
}

class JsonMiniReader(private val input: String) {
  private var pos = 0

  fun parseValue(): Any? {
    skipWhitespace()
    if (pos >= input.length) error("Unexpected end of JSON")
    return when (val ch = input[pos]) {
      '{' -> parseObject()
      '[' -> parseArray()
      '"' -> parseString()
      't', 'f' -> parseBoolean()
      'n' -> parseNull()
      '-', in '0'..'9' -> parseNumber()
      else -> error("Unexpected character '$ch' at $pos")
    }
  }

  private fun parseObject(): Map<String, Any?> {
    expect('{')
    val map = LinkedHashMap<String, Any?>()
    skipWhitespace()
    if (peek('}')) {
      pos++
      return map
    }
    while (true) {
      skipWhitespace()
      val key = parseString()
      skipWhitespace()
      expect(':')
      val value = parseValue()
      map[key] = value
      skipWhitespace()
      when {
        peek(',') -> pos++
        peek('}') -> {
          pos++
          return map
        }
        else -> error("Expected ',' or '}' at $pos")
      }
    }
  }

  private fun parseArray(): List<Any?> {
    expect('[')
    val list = ArrayList<Any?>()
    skipWhitespace()
    if (peek(']')) {
      pos++
      return list
    }
    while (true) {
      list.add(parseValue())
      skipWhitespace()
      when {
        peek(',') -> pos++
        peek(']') -> {
          pos++
          return list
        }
        else -> error("Expected ',' or ']' at $pos")
      }
    }
  }

  private fun parseString(): String {
    expect('"')
    val sb = StringBuilder()
    while (pos < input.length) {
      val ch = input[pos++]
      if (ch == '"') return sb.toString()
      if (ch == '\\') {
        if (pos >= input.length) error("Unterminated escape")
        when (val esc = input[pos++]) {
          '"' -> sb.append('"')
          '\\' -> sb.append('\\')
          '/' -> sb.append('/')
          'b' -> sb.append('\b')
          'f' -> sb.append('\u000C')
          'n' -> sb.append('\n')
          'r' -> sb.append('\r')
          't' -> sb.append('\t')
          'u' -> {
            if (pos + 4 > input.length) error("Invalid unicode escape")
            val hex = input.substring(pos, pos + 4)
            pos += 4
            sb.append(hex.toInt(16).toChar())
          }
          else -> sb.append(esc)
        }
      } else {
        sb.append(ch)
      }
    }
    error("Unterminated JSON string")
  }

  private fun parseNumber(): Number {
    val start = pos
    if (peek('-')) pos++
    while (pos < input.length && input[pos].isDigit()) pos++
    var isDouble = false
    if (pos < input.length && input[pos] == '.') {
      isDouble = true
      pos++
      while (pos < input.length && input[pos].isDigit()) pos++
    }
    if (pos < input.length && (input[pos] == 'e' || input[pos] == 'E')) {
      isDouble = true
      pos++
      if (pos < input.length && (input[pos] == '+' || input[pos] == '-')) pos++
      while (pos < input.length && input[pos].isDigit()) pos++
    }
    val raw = input.substring(start, pos)
    return if (isDouble) {
      raw.toDouble()
    } else {
      raw.toLongOrNull() ?: raw.toDouble()
    }
  }

  private fun parseBoolean(): Boolean =
    when {
      input.startsWith("true", pos) -> {
        pos += 4
        true
      }
      input.startsWith("false", pos) -> {
        pos += 5
        false
      }
      else -> error("Invalid boolean at $pos")
    }

  private fun parseNull(): Any? {
    if (input.startsWith("null", pos)) {
      pos += 4
      return null
    }
    error("Invalid null at $pos")
  }

  private fun skipWhitespace() {
    while (pos < input.length && input[pos].isWhitespace()) pos++
  }

  private fun peek(c: Char): Boolean = pos < input.length && input[pos] == c

  private fun expect(c: Char) {
    if (pos >= input.length || input[pos] != c) {
      error("Expected '$c' at $pos")
    }
    pos++
  }
}
