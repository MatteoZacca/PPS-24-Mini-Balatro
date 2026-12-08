ThisBuild / scalaVersion := "3.10.1"
ThisBuild / organization := "it.unibo.pps"

lazy val root = project
  .in(file("."))
  .aggregate(core.jvm, core.js)
  .settings(
    name           := "mini-balatro",
    publish / skip := true
  )

// Domain and application code, compiled once for the JVM and once for JavaScript.
lazy val core = crossProject(JVMPlatform, JSPlatform)
  .crossType(CrossType.Full)
  .in(file("modules/core"))
  .settings(
    name := "mini-balatro-core",
    scalacOptions ++= Seq("-deprecation", "-feature", "-unchecked"),
    libraryDependencies += "org.scalatest" %%% "scalatest" % "3.2.20" % Test
  )
