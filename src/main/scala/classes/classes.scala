package classes

// import library
import upickle.default.ReadWriter

case class LegoPiece(
    partNumber: Int,
    price: Option[Double],
    color: String
) derives ReadWriter

case class LegoPieceCount(
    piece: LegoPiece,
    count: Int
) derives ReadWriter

case class LegoSet(
    number: Int,
    name: String,
    pieces: List[LegoPieceCount]
) derives ReadWriter

case class Category(
    category: String,
    sets: List[LegoSet]
) derives ReadWriter
