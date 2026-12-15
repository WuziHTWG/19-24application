package main

import classes.Category

object http extends cask.MainRoutes:
    override def host = "0.0.0.0"
    override def port = 8080

    import DB.*
    import upickle.default.*

    def json[T: Writer](value: T, status: Int = 200) =
        cask.Response(writeJs(value), statusCode = status)

    @cask.get("/api/categories")
    def outCat() = db.categories.foldLeft("")((acc, b) => acc + " " + b.category)

    @cask.get("/api/courses/:id")
    def course(id: String) = db.categories.find(_.category == id) match
        case Some(c) => json(c)
        case None    => json(ujson.Obj("error" -> s"no course $id"), 404)
    @cask.get("/api/cats")
    def categor(category: Option[String] = None) =
        json(db.categories.filter(c => category.forall(_ == c.category)))

    initialize()
