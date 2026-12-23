package main

import cask.main.Routes
import DB.*
import upickle.default.*
import utility.http.*

object http extends cask.MainRoutes:
    // override def host = "0.0.0.0"
    override def port = 8080

    val apiRoutes = Seq(Api)
    val htmlRoutes = Seq(html.Html)
    override def allRoutes: Seq[Routes] = apiRoutes ++ htmlRoutes
