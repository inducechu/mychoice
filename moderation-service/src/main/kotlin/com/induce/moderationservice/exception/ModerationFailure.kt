package com.induce.moderationservice.exception

class ModerationFailure(val error: ApiFailure) : RuntimeException(error.message)
