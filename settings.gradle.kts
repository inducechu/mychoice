rootProject.name = "mychoice"

include(":auth-service")
include(":eureka-server")
include(":gateway-service")
include(":user-service")
include(":university-service")
include(":content-service")
include(":questions-service")
include(":moderation-service")

include(":common")
include(":common:outbox")
include(":common-proto")
