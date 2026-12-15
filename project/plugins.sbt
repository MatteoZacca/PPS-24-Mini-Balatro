addSbtPlugin("org.scala-js"          % "sbt-scalajs"              % "1.23.0")
addSbtPlugin("org.portable-scala"    % "sbt-scalajs-crossproject" % "1.4.0")
addSbtPlugin("com.eed3si9n"          % "sbt-assembly"             % "2.5.0")
addSbtPlugin("org.scalameta"         % "sbt-scalafmt"             % "2.6.2")
addSbtPlugin("ch.epfl.scala"         % "sbt-scalafix"             % "0.14.10")
addSbtPlugin("org.scoverage"         % "sbt-scoverage"            % "2.4.5")
addSbtPlugin("com.github.sbt"        % "sbt-header"               % "5.11.0")
addSbtPlugin("software.purpledragon" % "sbt-dependency-lock"      % "1.5.1")

libraryDependencies += "org.scala-js" %% "scalajs-env-jsdom-nodejs" % "1.1.1"
