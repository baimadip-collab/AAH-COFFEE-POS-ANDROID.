package com.aahcoffee.pos

import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Bg = Color(0xFF101114)
private val Panel = Color(0xFF191B20)
private val Panel2 = Color(0xFF22252C)
private val Accent = Color(0xFFC99A58)
private val AccentLight = Color(0xFFE6BD7D)
private val Muted = Color(0xFFA7A19A)
private val Green = Color(0xFF5EB58A)
private val White = Color(0xFFF4EEE5)

private fun money(value: Long): String = "Rp " + NumberFormat.getIntegerInstance(Locale("id", "ID")).format(value)

class Product(val id: Long, val category: String, val name: String, val price: Long, val active: Boolean = true)
data class Sale(val id: Long, val invoice: String, val created: String, val total: Long, val paid: Long, val change: Long)
data class CartLine(val product: Product, val qty: Int)

class CafeDb(context: android.content.Context) : SQLiteOpenHelper(context, "aah_coffee_android.db", null, 1) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE products(id INTEGER PRIMARY KEY AUTOINCREMENT, category TEXT NOT NULL, name TEXT NOT NULL, price INTEGER NOT NULL, active INTEGER NOT NULL DEFAULT 1)")
        db.execSQL("CREATE TABLE sales(id INTEGER PRIMARY KEY AUTOINCREMENT, invoice TEXT UNIQUE, created_at TEXT NOT NULL, subtotal INTEGER NOT NULL, discount INTEGER NOT NULL, total INTEGER NOT NULL, paid INTEGER NOT NULL, change_amount INTEGER NOT NULL)")
        db.execSQL("CREATE TABLE sale_items(id INTEGER PRIMARY KEY AUTOINCREMENT, sale_id INTEGER NOT NULL, product_name TEXT NOT NULL, price INTEGER NOT NULL, qty INTEGER NOT NULL, line_total INTEGER NOT NULL)")
        db.execSQL("CREATE TABLE settings(key TEXT PRIMARY KEY, value TEXT)")
        val seed = listOf(
            Triple("COFFEE", "Americano", 5000L), Triple("COFFEE", "AAH Latte", 8000L),
            Triple("COFFEE", "AAH Aren Latte", 10000L), Triple("COFFEE", "Spanish Latte", 10000L),
            Triple("COFFEE", "Kelp Coffee", 10000L), Triple("COFFEE", "Regal Latte", 10000L),
            Triple("COFFEE", "Creamy Oat Latte", 10000L), Triple("COFFEE", "Signature Delight Coffee", 12000L),
            Triple("COFFEE", "Mont Blanc", 12000L), Triple("COFFEE", "CranCoff", 12000L),
            Triple("NON COFFEE", "Lychee Tea Squash", 6000L), Triple("NON COFFEE", "Orange Squash", 6000L),
            Triple("NON COFFEE", "Melon Squash", 6000L), Triple("NON COFFEE", "Lemon Health", 6000L),
            Triple("NON COFFEE", "Milky Orange", 10000L), Triple("NON COFFEE", "AAH Choco", 10000L),
            Triple("NON COFFEE", "Matcha Latte", 12000L)
        )
        seed.forEach { (cat, name, price) ->
            val v = ContentValues().apply { put("category", cat); put("name", name); put("price", price); put("active", 1) }
            db.insert("products", null, v)
        }
        listOf("shop_name" to "AAH COFFEE", "shop_address" to "Jl. Orang Kayo Hitam, Sulanjana, Jambi Timur", "instagram" to "@aah.coffee", "receipt_footer" to "Terima kasih sudah mampir!")
            .forEach { (k, value) -> val v = ContentValues().apply { put("key", k); put("value", value) }; db.insert("settings", null, v) }
    }
    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {}

    fun products(): List<Product> {
        val out = mutableListOf<Product>(); readableDatabase.rawQuery("SELECT * FROM products ORDER BY category,name", null).use { c ->
            while (c.moveToNext()) out.add(Product(c.getLong(0), c.getString(1), c.getString(2), c.getLong(3), c.getInt(4) == 1))
        }; return out
    }
    fun saveProduct(id: Long?, category: String, name: String, price: Long) {
        val v = ContentValues().apply { put("category", category); put("name", name); put("price", price); put("active", 1) }
        if (id == null) writableDatabase.insert("products", null, v) else writableDatabase.update("products", v, "id=?", arrayOf(id.toString()))
    }
    fun deleteProduct(id: Long) { val v = ContentValues().apply { put("active", 0) }; writableDatabase.update("products", v, "id=?", arrayOf(id.toString())) }
    fun checkout(lines: List<CartLine>, paid: Long): Boolean {
        val total = lines.sumOf { it.product.price * it.qty }; if (lines.isEmpty() || paid < total) return false
        val db = writableDatabase; db.beginTransaction()
        try {
            val invoice = "AAH-${SimpleDateFormat("yyMMdd-HHmmss", Locale.US).format(Date())}"
            val v = ContentValues().apply { put("invoice", invoice); put("created_at", SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())); put("subtotal", total); put("discount", 0); put("total", total); put("paid", paid); put("change_amount", paid-total) }
            val saleId = db.insertOrThrow("sales", null, v)
            lines.forEach { line -> val item = ContentValues().apply { put("sale_id", saleId); put("product_name", line.product.name); put("price", line.product.price); put("qty", line.qty); put("line_total", line.product.price * line.qty) }; db.insert("sale_items", null, item) }
            db.setTransactionSuccessful()
        } finally { db.endTransaction() }
        return true
    }
    fun sales(): List<Sale> { val out=mutableListOf<Sale>(); readableDatabase.rawQuery("SELECT id,invoice,created_at,total,paid,change_amount FROM sales ORDER BY id DESC", null).use { c -> while(c.moveToNext()) out.add(Sale(c.getLong(0),c.getString(1),c.getString(2),c.getLong(3),c.getLong(4),c.getLong(5))) }; return out }
    fun todayTotal(): Long { val today=SimpleDateFormat("yyyy-MM-dd",Locale.US).format(Date()); readableDatabase.rawQuery("SELECT COALESCE(SUM(total),0) FROM sales WHERE substr(created_at,1,10)=?", arrayOf(today)).use { c -> c.moveToFirst(); return c.getLong(0) } }
    fun todayCount(): Int { val today=SimpleDateFormat("yyyy-MM-dd",Locale.US).format(Date()); readableDatabase.rawQuery("SELECT COUNT(*) FROM sales WHERE substr(created_at,1,10)=?", arrayOf(today)).use { c -> c.moveToFirst(); return c.getInt(0) } }
    fun allTimeTotal(): Long { readableDatabase.rawQuery("SELECT COALESCE(SUM(total),0) FROM sales", null).use { c -> c.moveToFirst(); return c.getLong(0) } }
    fun setting(key: String, fallback: String): String { readableDatabase.rawQuery("SELECT value FROM settings WHERE key=?", arrayOf(key)).use { c -> return if(c.moveToFirst()) c.getString(0) else fallback } }
    fun setSetting(key: String, value: String) { val v=ContentValues().apply { put("key",key); put("value",value) }; writableDatabase.insertWithOnConflict("settings",null,v,SQLiteDatabase.CONFLICT_REPLACE) }
}

class MainActivity : ComponentActivity() {
    private lateinit var db: CafeDb
    override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState); db=CafeDb(this); setContent { AahApp(db) } }
}

@Composable fun AahApp(db: CafeDb) {
    val context = LocalContext.current
    var page by remember { mutableStateOf("Dashboard") }
    var refresh by remember { mutableIntStateOf(0) }
    val products = remember(refresh) { db.products().filter { it.active } }
    val sales = remember(refresh) { db.sales() }
    var cart by remember { mutableStateOf(listOf<CartLine>()) }
    var showProductDialog by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Product?>(null) }
    var showCheckout by remember { mutableStateOf(false) }
    var shopName by remember { mutableStateOf(db.setting("shop_name", "AAH COFFEE")) }
    MaterialTheme(colorScheme = darkColorScheme(primary=Accent, secondary=AccentLight, background=Bg, surface=Panel, onBackground=White, onSurface=White)) {
        Column(Modifier.fillMaxSize().background(Bg)) {
            Row(Modifier.fillMaxWidth().background(Color(0xFF17100C)).padding(horizontal=18.dp, vertical=15.dp), verticalAlignment=Alignment.CenterVertically) {
                Text("◒", color=AccentLight, fontSize=26.sp, fontWeight=FontWeight.Bold); Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) { Text(shopName, color=White, fontWeight=FontWeight.Bold, fontSize=16.sp); Text("POINT OF SALES", color=Muted, fontSize=10.sp, letterSpacing=2.sp) }
                Text("● OFFLINE", color=Green, fontSize=11.sp, fontWeight=FontWeight.Bold)
                IconButton(onClick={ page="Pengaturan" }) { Icon(Icons.Default.Settings, contentDescription="Pengaturan", tint=AccentLight) }
            }
            Box(Modifier.weight(1f).fillMaxWidth()) {
                when(page) {
                    "Dashboard" -> Dashboard(db, refresh, sales)
                    "Kasir" -> Cashier(products, cart, { p -> val old=cart.find { it.product.id==p.id }; cart=if(old==null) cart+CartLine(p,1) else cart.map { if(it.product.id==p.id) it.copy(qty=it.qty+1) else it } }, { id -> cart=cart.mapNotNull { if(it.product.id==id) if(it.qty>1) it.copy(qty=it.qty-1) else null else it } }, { showCheckout=true })
                    "Menu" -> ProductScreen(products, { editing=it; showProductDialog=true }, { id -> db.deleteProduct(id); refresh++ }, { editing=null; showProductDialog=true })
                    "Invoice" -> InvoiceScreen(sales)
                    "Laporan" -> ReportScreen(db, refresh)
                    else -> SettingsScreen(db, shopName, { shopName=it; db.setSetting("shop_name",it) })
                }
            }
            NavigationBar(containerColor=Color(0xFF17100C), contentColor=AccentLight) {
                listOf("Dashboard" to Icons.Default.Dashboard, "Kasir" to Icons.Default.PointOfSale, "Menu" to Icons.Default.LocalCafe, "Invoice" to Icons.Default.ReceiptLong, "Lainnya" to Icons.Default.MoreHoriz).forEach { (label, icon) ->
                    NavigationBarItem(selected=page==label || (label=="Lainnya" && page in listOf("Laporan","Pengaturan")), onClick={ page=if(label=="Lainnya") "Laporan" else label }, icon={ Icon(icon,null) }, label={ Text(label,fontSize=10.sp) }, colors=NavigationBarItemDefaults.colors(selectedIconColor=AccentLight,selectedTextColor=AccentLight,indicatorColor=Color(0xFF49301D),unselectedIconColor=Muted,unselectedTextColor=Muted))
                }
            }
        }
    }
    if(showProductDialog) ProductDialog(editing, { cat,name,price -> db.saveProduct(editing?.id,cat,name,price); showProductDialog=false; refresh++ }, { showProductDialog=false })
    if(showCheckout) CheckoutDialog(cart, { paid -> if(db.checkout(cart,paid)) { cart= emptyList(); showCheckout=false; refresh++; Toast.makeText(context, "Transaksi berhasil disimpan", Toast.LENGTH_SHORT).show() } }, { showCheckout=false })
}

@Composable private fun Dashboard(db: CafeDb, refresh: Int, sales: List<Sale>) {
    val today=db.todayTotal(); val count=db.todayCount(); val total=db.allTimeTotal()
    LazyColumn(Modifier.fillMaxSize().padding(horizontal=16.dp), verticalArrangement=Arrangement.spacedBy(12.dp), contentPadding=PaddingValues(top=18.dp,bottom=20.dp)) {
        item { Text("Point of Sales", color=White, fontSize=23.sp, fontWeight=FontWeight.Bold); Text("Overview • Ringkasan mini cafe", color=Muted, fontSize=12.sp) }
        item { Row(horizontalArrangement=Arrangement.spacedBy(10.dp)) { MetricCard("Omzet hari ini",money(today),"Penjualan hari ini",Modifier.weight(1f)); MetricCard("Transaksi",count.toString(),"Invoice hari ini",Modifier.weight(1f)) } }
        item { Row(horizontalArrangement=Arrangement.spacedBy(10.dp)) { MetricCard("Total penjualan",money(total),"Seluruh transaksi",Modifier.weight(1f)); MetricCard("Menu aktif",db.products().count{it.active}.toString(),"Pilihan minuman",Modifier.weight(1f)) } }
        item { PanelCard { Text("Earnings", color=AccentLight, fontSize=11.sp, fontWeight=FontWeight.Bold); Text("Tracking our sales", color=White, fontSize=17.sp, fontWeight=FontWeight.SemiBold); Spacer(Modifier.height(14.dp)); Row(Modifier.fillMaxWidth().height(125.dp), horizontalArrangement=Arrangement.SpaceEvenly, verticalAlignment=Alignment.Bottom) { val max=sales.take(7).maxOfOrNull{it.total}?.coerceAtLeast(1) ?: 1L; (0..6).forEach { i -> val amount=sales.getOrNull(6-i)?.total ?: 0L; Column(horizontalAlignment=Alignment.CenterHorizontally, verticalArrangement=Arrangement.Bottom) { Box(Modifier.width(19.dp).height((100f*amount/max).coerceAtLeast(if(amount>0) 8f else 3f).dp).background(Accent, RoundedCornerShape(topStart=5.dp,topEnd=5.dp))); Spacer(Modifier.height(5.dp)); Text(listOf("M","S","S","R","K","J","S")[i], color=Muted, fontSize=9.sp) } } } } }
        item { Text("Invoice terbaru", color=White, fontSize=16.sp, fontWeight=FontWeight.Bold) }
        if(sales.isEmpty()) item { EmptyPanel("Belum ada transaksi. Mulai penjualan dari menu Kasir.") }
        items(sales.take(5)) { sale -> SaleRow(sale) }
    }
}

@Composable private fun MetricCard(title:String,value:String,note:String,modifier:Modifier=Modifier) { PanelCard(modifier) { Text(title,color=Muted,fontSize=11.sp); Spacer(Modifier.height(7.dp)); Text(value,color=AccentLight,fontSize=20.sp,fontWeight=FontWeight.Bold); Spacer(Modifier.height(3.dp)); Text(note,color=Muted,fontSize=10.sp) } }
@Composable private fun PanelCard(modifier: Modifier=Modifier, content:@Composable ColumnScope.()->Unit) { Column(modifier.fillMaxWidth().background(Panel, RoundedCornerShape(16.dp)).padding(15.dp), content=content) }
@Composable private fun EmptyPanel(message:String) { PanelCard { Text(message,color=Muted,fontSize=12.sp) } }

@Composable private fun Cashier(products:List<Product>, cart:List<CartLine>, add:(Product)->Unit, remove:(Long)->Unit, checkout:()->Unit) {
    var category by remember { mutableStateOf("ALL") }
    val shown=products.filter { category=="ALL" || it.category==category }
    val total=cart.sumOf { it.product.price*it.qty }
    Column(Modifier.fillMaxSize().padding(horizontal=16.dp)) {
        Text("Kasir",color=White,fontSize=23.sp,fontWeight=FontWeight.Bold,modifier=Modifier.padding(top=18.dp)); Text("Pilih minuman untuk dimasukkan ke keranjang",color=Muted,fontSize=12.sp)
        Row(Modifier.padding(vertical=12.dp),horizontalArrangement=Arrangement.spacedBy(8.dp)) { listOf("ALL","COFFEE","NON COFFEE").forEach { FilterChip(selected=category==it,onClick={category=it},label={Text(if(it=="ALL") "Semua" else it)}, colors=FilterChipDefaults.filterChipColors(selectedContainerColor=Accent,selectedLabelColor=Color.Black)) } }
        LazyColumn(Modifier.weight(1f), verticalArrangement=Arrangement.spacedBy(8.dp)) { items(shown) { p -> Row(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(12.dp)).clickable { add(p) }.padding(13.dp),verticalAlignment=Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Text(p.name,color=White,fontWeight=FontWeight.SemiBold); Text(p.category,color=Muted,fontSize=10.sp) }; Text(money(p.price),color=AccentLight,fontWeight=FontWeight.Bold); Spacer(Modifier.width(10.dp)); Icon(Icons.Default.AddCircle,color=Accent,contentDescription="Tambah") } } }
        PanelCard { Text("Keranjang • ${cart.sumOf{it.qty}} item",color=AccentLight,fontWeight=FontWeight.Bold); if(cart.isEmpty()) Text("Belum ada minuman dipilih",color=Muted,fontSize=12.sp) else cart.forEach { line -> Row(Modifier.fillMaxWidth().padding(top=7.dp),verticalAlignment=Alignment.CenterVertically) { Text("${line.product.name}  ×${line.qty}",color=White,modifier=Modifier.weight(1f),fontSize=12.sp); Text(money(line.product.price*line.qty),color=White,fontSize=12.sp); IconButton(onClick={remove(line.product.id)}) { Icon(Icons.Default.RemoveCircleOutline,null,tint=Accent) } } }; Divider(color=Panel2,modifier=Modifier.padding(vertical=8.dp)); Row(verticalAlignment=Alignment.CenterVertically) { Text("TOTAL",color=Muted,modifier=Modifier.weight(1f)); Text(money(total),color=AccentLight,fontSize=20.sp,fontWeight=FontWeight.Bold) }; Button(onClick=checkout,enabled=cart.isNotEmpty(),modifier=Modifier.fillMaxWidth().padding(top=8.dp),colors=ButtonDefaults.buttonColors(containerColor=Accent,contentColor=Color.Black)) { Text("LANJUT PEMBAYARAN") } }
    }
}

@Composable private fun ProductScreen(products:List<Product>, edit:(Product)->Unit, delete:(Long)->Unit, add:()->Unit) {
    Column(Modifier.fillMaxSize().padding(horizontal=16.dp)) { Row(Modifier.fillMaxWidth().padding(top=18.dp,bottom=12.dp),verticalAlignment=Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Text("Menu Minuman",color=White,fontSize=23.sp,fontWeight=FontWeight.Bold); Text("Kelola nama, kategori, dan harga",color=Muted,fontSize=12.sp) }; Button(onClick=add,colors=ButtonDefaults.buttonColors(containerColor=Accent,contentColor=Color.Black)) { Icon(Icons.Default.Add,null); Text("Tambah") } }; LazyColumn(verticalArrangement=Arrangement.spacedBy(8.dp)) { items(products) { p -> Row(Modifier.fillMaxWidth().background(Panel,RoundedCornerShape(12.dp)).padding(13.dp),verticalAlignment=Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Text(p.name,color=White,fontWeight=FontWeight.SemiBold); Text(p.category,color=Muted,fontSize=10.sp) }; Text(money(p.price),color=AccentLight,fontWeight=FontWeight.Bold); IconButton(onClick={edit(p)}) { Icon(Icons.Default.Edit,null,tint=AccentLight) }; IconButton(onClick={delete(p.id)}) { Icon(Icons.Default.DeleteOutline,null,tint=Color(0xFFD97870)) } } } } }
}

@Composable private fun ProductDialog(product:Product?, save:(String,String,Long)->Unit, close:()->Unit) {
    var name by remember { mutableStateOf(product?.name ?: "") }; var price by remember { mutableStateOf(product?.price?.toString() ?: "") }; var category by remember { mutableStateOf(product?.category ?: "COFFEE") }
    AlertDialog(onDismissRequest=close,containerColor=Panel,title={Text(if(product==null) "Tambah Menu" else "Edit Menu",color=White)},text={ Column(verticalArrangement=Arrangement.spacedBy(9.dp)) { OutlinedTextField(value=name,onValueChange={name=it},label={Text("Nama minuman")}); OutlinedTextField(value=price,onValueChange={price=it.filter(Char::isDigit)},label={Text("Harga (Rp)")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number)); Row { FilterChip(selected=category=="COFFEE",onClick={category="COFFEE"},label={Text("Coffee")}); Spacer(Modifier.width(8.dp)); FilterChip(selected=category=="NON COFFEE",onClick={category="NON COFFEE"},label={Text("Non Coffee")}) } } },confirmButton={TextButton(onClick={if(name.isNotBlank() && (price.toLongOrNull() ?: 0)>0) save(category,name.trim(),price.toLong())}) { Text("SIMPAN",color=AccentLight) }},dismissButton={TextButton(onClick=close){Text("BATAL",color=Muted)}})
}

@Composable private fun CheckoutDialog(cart:List<CartLine>, pay:(Long)->Unit, close:()->Unit) {
    val total=cart.sumOf{it.product.price*it.qty}; var paid by remember { mutableStateOf(total.toString()) }; val change=(paid.toLongOrNull() ?: 0)-total
    AlertDialog(onDismissRequest=close,containerColor=Panel,title={Text("Pembayaran",color=White)},text={Column(verticalArrangement=Arrangement.spacedBy(9.dp)){Text("Total: ${money(total)}",color=AccentLight,fontWeight=FontWeight.Bold,fontSize=18.sp); OutlinedTextField(value=paid,onValueChange={paid=it.filter(Char::isDigit)},label={Text("Uang diterima (Rp)")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number)); Text("Kembalian: ${money(change.coerceAtLeast(0))}",color=if(change>=0) Green else Color(0xFFD97870))}},confirmButton={TextButton(onClick={if((paid.toLongOrNull() ?: 0)>=total) pay(paid.toLong())}){Text("SIMPAN TRANSAKSI",color=AccentLight)}},dismissButton={TextButton(onClick=close){Text("BATAL",color=Muted)}})
}

@Composable private fun InvoiceScreen(sales:List<Sale>) { Column(Modifier.fillMaxSize().padding(horizontal=16.dp)) { Text("Invoice",color=White,fontSize=23.sp,fontWeight=FontWeight.Bold,modifier=Modifier.padding(top=18.dp)); Text("Riwayat transaksi tersimpan",color=Muted,fontSize=12.sp,modifier=Modifier.padding(bottom=12.dp)); if(sales.isEmpty()) EmptyPanel("Belum ada invoice.") else LazyColumn(verticalArrangement=Arrangement.spacedBy(8.dp)){items(sales){SaleRow(it)}} } }
@Composable private fun SaleRow(sale:Sale) { Row(Modifier.fillMaxWidth().background(Panel,RoundedCornerShape(12.dp)).padding(13.dp),verticalAlignment=Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Text(sale.invoice,color=White,fontWeight=FontWeight.SemiBold,fontSize=12.sp); Text(sale.created,color=Muted,fontSize=10.sp) }; Column(horizontalAlignment=Alignment.End) { Text(money(sale.total),color=AccentLight,fontWeight=FontWeight.Bold); Text("Lunas",color=Green,fontSize=10.sp) } } }
@Composable private fun ReportScreen(db:CafeDb, refresh:Int) { val sales=db.sales(); val total=sales.sumOf{it.total}; Column(Modifier.fillMaxSize().padding(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){ Text("Laporan Penjualan",color=White,fontSize=23.sp,fontWeight=FontWeight.Bold); MetricCard("Total omzet",money(total),"Seluruh transaksi"); MetricCard("Jumlah invoice",sales.size.toString(),"Transaksi tersimpan"); MetricCard("Rata-rata transaksi",money(if(sales.isEmpty()) 0 else total/sales.size),"Per invoice"); Text("Catatan: laporan ini menghitung semua transaksi yang tersimpan di perangkat.",color=Muted,fontSize=11.sp) } }
@Composable private fun SettingsScreen(db:CafeDb, current:String, onSave:(String)->Unit) { var name by remember(current){mutableStateOf(current)}; var address by remember { mutableStateOf(db.setting("shop_address","")) }; var instagram by remember { mutableStateOf(db.setting("instagram","")) }; Column(Modifier.fillMaxSize().padding(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){ Text("Pengaturan",color=White,fontSize=23.sp,fontWeight=FontWeight.Bold); PanelCard { Text("Identitas Mini Cafe",color=AccentLight,fontWeight=FontWeight.Bold); OutlinedTextField(value=name,onValueChange={name=it},label={Text("Nama cafe")},modifier=Modifier.fillMaxWidth()); OutlinedTextField(value=address,onValueChange={address=it},label={Text("Alamat")},modifier=Modifier.fillMaxWidth()); OutlinedTextField(value=instagram,onValueChange={instagram=it},label={Text("Instagram / kontak")},modifier=Modifier.fillMaxWidth()); Button(onClick={onSave(name);db.setSetting("shop_address",address);db.setSetting("instagram",instagram)},modifier=Modifier.fillMaxWidth(),colors=ButtonDefaults.buttonColors(containerColor=Accent,contentColor=Color.Black)){Text("SIMPAN PENGATURAN")} }; Text("AAH COFFEE POS Android • Versi 1.0.0",color=Muted,fontSize=11.sp) } }

