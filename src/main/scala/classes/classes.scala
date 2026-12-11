package classes

import upickle.default.ReadWriter

case class LegoPiece(
    partNumber: Int,
    price: Double,
    color: String
)

case class LegoSet(
    number: Int,
    category: String,
    pieces: Map[LegoPiece, Int]
)

case class Category(
    name: String,
    sets: List[LegoSet]
) derives ReadWriter
