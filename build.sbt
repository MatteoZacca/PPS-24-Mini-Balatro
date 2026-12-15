import scala.sys.process.{Process, ProcessLogger}
import scala.util.Try

// Derives a SemVer-compatible version from Git state for local/PR builds.
// Official CI releases inject RELEASE_VERSION instead.
// --long guarantees "<tag>-<count>-g<hash>" even on exact tags; hyphenated
// pre-release tags (e.g. 1.0.0-beta.1) append ".<count>+<hash>" to stay valid SemVer.
def dvcsFallbackVersion(): String = {
  val silent    = ProcessLogger(_ => (), _ => ())
  val described = Try(
    Process(Seq("git", "describe", "--tags", "--long", "--abbrev=7")).!!(silent).trim
  ).toOption

  val gitDescribePattern = """^v?(.+)-(\d+)-g([0-9a-f]+)$""".r

  described match {
    case Some(gitDescribePattern(tag, "0", _)) =>
      tag
    case Some(gitDescribePattern(tag, cnt, hash)) =>
      // If tag already has a pre-release suffix (e.g. "1.0.0-beta.1"), append ".3+hash"
      if (tag.contains("-")) s"$tag.$cnt+$hash" else s"$tag-$cnt+$hash"
    case Some(_) =>
      "0.1.0-local"
    case None =>
      val ts = Try(
        Process(Seq("git", "log", "-n1", "--date=format:%Y%m%dT%H%M%S", "--format=%cd"))
          .!!(silent)
          .trim
      ).getOrElse("local")
      s"0.1.0-$ts"
  }
}

ThisBuild / scalaVersion      := "3.10.1"
ThisBuild / organization      := "it.unibo.pps"
ThisBuild / version           := sys.env.getOrElse("RELEASE_VERSION", dvcsFallbackVersion())
ThisBuild / semanticdbEnabled := true

val munitVersion   = "1.3.6"
val upickleVersion = "4.4.3"
val laminarVersion = "17.2.1"

val commonSettings = Seq(
  scalacOptions ++= Seq("-deprecation", "-feature", "-unchecked", "-Wunused:all", "-Werror"),
  libraryDependencies += "org.scalameta" %%% "munit" % munitVersion % Test,
  // our own modules are not third-party dependencies, so the lock files leave them out
  dependencyLockModuleFilter := moduleFilter(organization = "it.unibo.pps")
)

lazy val root = project
  .in(file("."))
  .aggregate(core.jvm, core.js, jvmApp, jsApp)
  .settings(
    name           := "mini-balatro",
    publish / skip := true
  )

// domain + application, shared by both platforms
lazy val core = crossProject(JVMPlatform, JSPlatform)
  .crossType(CrossType.Full)
  .in(file("modules/core"))
  .settings(commonSettings)
  .settings(
    name                                  := "mini-balatro-core",
    libraryDependencies += "com.lihaoyi" %%% "upickle" % upickleVersion
  )

lazy val jvmApp = project
  .in(file("modules/jvm-app"))
  .dependsOn(core.jvm)
  .settings(commonSettings)
  .settings(
    name                       := "mini-balatro-jvm",
    Compile / mainClass        := Some("minibalatro.jvm.JvmMain"),
    assembly / assemblyJarName := s"mini-balatro-${version.value}.jar"
  )

lazy val jsApp = project
  .in(file("modules/js-app"))
  .enablePlugins(ScalaJSPlugin)
  .dependsOn(core.js)
  .settings(commonSettings)
  .settings(
    name                                := "mini-balatro-js",
    scalaJSUseMainModuleInitializer     := true,
    libraryDependencies += "com.raquo" %%% "laminar" % laminarVersion,
    // tests and `run` use a fake DOM from the jsdom npm package (npm ci)
    jsEnv := new org.scalajs.jsenv.jsdomnodejs.JSDOMNodeJSEnv()
  )

addCommandAlias("fmtCheck", "scalafmtCheckAll; scalafmtSbtCheck")
addCommandAlias("lint", "scalafixAll --check")
addCommandAlias("coverageJvm", "coverage; coreJVM/test; jvmApp/test; coverageAggregate")
