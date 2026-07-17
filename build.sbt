scalaVersion := "3.8.4"
val pekkoVersion = "1.6.0"

lazy val root = rootProject
  .settings(
    name := "smart-home-alarm-system",
    idePackagePrefix := Some("com.baldo3000.shas"),
    libraryDependencies ++= Seq(
      "org.scalatest" %% "scalatest" % "3.2.20" % Test,
      "org.apache.pekko" %% "pekko-actor-typed" % pekkoVersion,
      "org.apache.pekko" %% "pekko-actor-testkit-typed" % pekkoVersion % Test,
      "ch.qos.logback" % "logback-classic" % "1.5.38"
    )
  )
