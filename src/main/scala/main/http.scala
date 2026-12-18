package main

import classes.LegoSet
import scala.collection.mutable
import scala.util.Try
import cask.main.Routes

object http extends cask.MainRoutes:
    // override def host = "0.0.0.0"
    override def port = 8080

    import DB.*
    import upickle.default.*
    import utility.http.*

    val apiRoutes = Seq(Api)
    val htmlRoutes = Seq(html.Html)
    override def allRoutes: Seq[Routes] = apiRoutes ++ htmlRoutes
