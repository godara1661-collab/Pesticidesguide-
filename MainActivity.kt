package com.pesticideguide

import android.content.Context
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.*

data class Pesticide(val id:Long,val name:String,val technical:String,val formulation:String,val crop:String,val pest:String,val dose:String,val water:String,val mode:String,val timing:String,val notes:String,val favorite:Boolean=false)

object Codec {
 fun encode(list:List<Pesticide>):String {
  val r=JSONObject().put("app","Pesticide Guide").put("formatVersion",1).put("createdAt",System.currentTimeMillis())
  val a=JSONArray(); list.forEach{p->a.put(JSONObject().apply{
   put("id",p.id);put("name",p.name);put("technical",p.technical);put("formulation",p.formulation);put("crop",p.crop);put("pest",p.pest);put("dose",p.dose);put("water",p.water);put("mode",p.mode);put("timing",p.timing);put("notes",p.notes);put("favorite",p.favorite)
  })}; return r.put("products",a).toString(2)
 }
 fun decode(s:String):List<Pesticide>{val a=JSONObject(s).getJSONArray("products");return (0 until a.length()).map{val o=a.getJSONObject(it);Pesticide(o.getLong("id"),o.getString("name"),o.optString("technical"),o.optString("formulation"),o.optString("crop"),o.optString("pest"),o.optString("dose"),o.optString("water"),o.optString("mode"),o.optString("timing"),o.optString("notes"),o.optBoolean("favorite"))}}
}
class Store(c:Context){private val p=c.getSharedPreferences("db",0);fun load()=runCatching{Codec.decode(p.getString("data","{\"products\":[]}")!!)}.getOrDefault(emptyList());fun save(l:List<Pesticide>){p.edit().putString("data",Codec.encode(l)).apply()}}

class MainActivity:ComponentActivity(){
 lateinit var store:Store; var pending:String?=null; var restore:((String)->Unit)?=null
 val create=registerForActivityResult(ActivityResultContracts.CreateDocument("application/json")){u->if(u!=null)pending?.let{contentResolver.openOutputStream(u)?.bufferedWriter()?.use{x->x.write(it)}}}
 val open=registerForActivityResult(ActivityResultContracts.OpenDocument()){u->if(u!=null){val s=contentResolver.openInputStream(u)?.bufferedReader()?.use{it.readText()};if(s!=null)restore?.invoke(s)}}
 override fun onCreate(b:Bundle?){super.onCreate(b);store=Store(this);setContent{App(store.load(),{store.save(it)},{l->pending=Codec.encode(l);val n=SimpleDateFormat("yyyyMMdd_HHmm",Locale.US).format(Date());create.launch("pesticide_backup_$n.json")},{cb->restore=cb;open.launch(arrayOf("application/json","text/plain","*/*"))})}}
}

@Composable fun App(initial:List<Pesticide>,save:(List<Pesticide>)->Unit,backup:(List<Pesticide>)->Unit,restoreRequest:( (String)->Unit)->Unit){
 var list by remember{mutableStateOf(initial)};var page by remember{mutableStateOf("home")};var sel by remember{mutableStateOf<Pesticide?>(null)};var msg by remember{mutableStateOf("")}
 MaterialTheme(colorScheme=lightColorScheme(primary=Color(0xFF0B2417),secondary=Color(0xFF2E7D52))){Surface(Modifier.fillMaxSize(),color=Color(0xFFF5F7F4)){
  when(page){
   "home"->Home(list,{page="list"},{sel=null;page="edit"},{page="backup"})
   "list"->ListPage(list,{page="home"}){sel=it;page="detail"}
   "edit"->EditPage(sel,{page="home"}){p->list=if(sel==null)list+p else list.map{if(it.id==p.id)p else it};save(list);page="list"}
   "detail"->Detail(sel!!,{page="list"}){p->list=list.map{if(it.id==p.id)p else it};save(list);sel=p}
   "backup"->BackupPage({page="home"},{backup(list);msg="Backup created. Choose Google Drive in the file picker."},{restoreRequest{txt->runCatching{list=Codec.decode(txt);save(list);msg="Restored ${list.size} products.";page="home"}}},msg)
  }
 }}
}

@Composable fun Header(t:String,b:()->Unit){Row(Modifier.fillMaxWidth().padding(12.dp)){IconButton(b){Icon(Icons.Default.ArrowBack,null,tint=Color(0xFF0B2417))};Text(t,Modifier.padding(top=12.dp),style=MaterialTheme.typography.titleLarge,fontWeight=FontWeight.Bold,color=Color(0xFF0B2417))}}
@Composable fun Home(l:List<Pesticide>,browse:()->Unit,add:()->Unit,backup:()->Unit){Column(Modifier.fillMaxSize().padding(20.dp)){Spacer(Modifier.height(15.dp));Text("PESTICIDE",color=Color(0xFF2E7D52));Text("Guide",style=MaterialTheme.typography.headlineLarge,fontWeight=FontWeight.Bold,color=Color(0xFF0B2417));Text("Private • Offline • Backup protected",color=Color(0xFF526056));Spacer(Modifier.height(20.dp));Card(shape=RoundedCornerShape(22.dp),colors=CardDefaults.cardColors(containerColor=Color(0xFF0B2417))){Column(Modifier.padding(20.dp)){Text("YOUR LIBRARY",color=Color(0xFFB9E9C9));Text("${l.size}",color=Color.White,style=MaterialTheme.typography.displaySmall,fontWeight=FontWeight.Bold);Text("products",color=Color.White)}};Spacer(Modifier.height(15.dp));Button(browse,Modifier.fillMaxWidth()){Text("Browse & Search")};Spacer(Modifier.height(8.dp));OutlinedButton(add,Modifier.fillMaxWidth()){Text("Add New Product")};Spacer(Modifier.height(8.dp));OutlinedButton(backup,Modifier.fillMaxWidth()){Text("Backup / Restore")}}}
@Composable fun BackupPage(back:()->Unit,doBackup:()->Unit,doRestore:()->Unit,msg:String){Column(Modifier.fillMaxSize()){Header("Backup & Restore",back);Column(Modifier.padding(20.dp)){Text("Google Drive / Cloud Backup",fontWeight=FontWeight.Bold,color=Color(0xFF0B2417));Text("Create a JSON backup and choose Google Drive in the Android file picker.",color=Color(0xFF526056));Spacer(Modifier.height(15.dp));Button(doBackup,Modifier.fillMaxWidth()){Text("Create Backup")};Spacer(Modifier.height(8.dp));OutlinedButton(doRestore,Modifier.fillMaxWidth()){Text("Restore Backup")};if(msg.isNotBlank())Text(msg,Modifier.padding(top=15.dp),color=Color(0xFF2E7D52))}}}
@Composable fun ListPage(l:List<Pesticide>,back:()->Unit,open:(Pesticide)->Unit){var q by remember{mutableStateOf("")};Column{Header("Pesticides",back);OutlinedTextField(q,{q=it},Modifier.fillMaxWidth().padding(16.dp),placeholder={Text("Search product, technical, crop or pest")},singleLine=true);LazyColumn(contentPadding=PaddingValues(16.dp)){items(l.filter{q.isBlank()||listOf(it.name,it.technical,it.crop,it.pest).any{v->v.contains(q,true)}}){p->Card(Modifier.fillMaxWidth().clickable{open(p)},shape=RoundedCornerShape(18.dp)){Column(Modifier.padding(16.dp)){Text(p.name,fontWeight=FontWeight.Bold);Text("${p.technical} • ${p.crop} • ${p.pest}");Text("Dose: ${p.dose}")}}}}}}
@Composable fun Detail(p:Pesticide,back:()->Unit,update:(Pesticide)->Unit){Column{Header(p.name,back);LazyColumn(contentPadding=PaddingValues(16.dp)){item{Info("Technical",p.technical);Info("Formulation",p.formulation);Info("Crop",p.crop);Info("Pest / Disease",p.pest);Info("Dose",p.dose);Info("Water",p.water);Info("How it works",p.mode);Info("Timing",p.timing);Info("Notes",p.notes);Button({update(p.copy(favorite=!p.favorite))},Modifier.fillMaxWidth()){Text(if(p.favorite)"Remove Favorite" else "Add Favorite")}}}}}
@Composable fun Info(k:String,v:String){Column(Modifier.padding(vertical=5.dp)){Text(k,fontWeight=FontWeight.Bold);Text(v.ifBlank{"—"})}}
@Composable fun EditPage(old:Pesticide?,back:()->Unit,save:(Pesticide)->Unit){var n by remember{mutableStateOf(old?.name?:"")};var t by remember{mutableStateOf(old?.technical?:"")};var f by remember{mutableStateOf(old?.formulation?:"")};var c by remember{mutableStateOf(old?.crop?:"")};var p by remember{mutableStateOf(old?.pest?:"")};var d by remember{mutableStateOf(old?.dose?:"")};var w by remember{mutableStateOf(old?.water?:"")};var m by remember{mutableStateOf(old?.mode?:"")};var ti by remember{mutableStateOf(old?.timing?:"")};var no by remember{mutableStateOf(old?.notes?:"")};Column{Header(if(old==null)"Add Product" else "Edit Product",back);LazyColumn(contentPadding=PaddingValues(16.dp)){item{Field("Product / Brand",n){n=it};Field("Technical / Active ingredient",t){t=it};Field("Formulation",f){f=it};Field("Crop",c){c=it};Field("Pest / Disease",p){p=it};Field("Dose (label)",d){d=it};Field("Water quantity",w){w=it};Field("How it works",m){m=it};Field("Timing",ti){ti=it};Field("Notes",no){no=it};Button({save(Pesticide(old?.id?:System.currentTimeMillis(),n,t,f,c,p,d,w,m,ti,no,old?.favorite?:false))},enabled=n.isNotBlank(),Modifier.fillMaxWidth()){Text("Save Product")}}}}}
@Composable fun Field(label:String,v:String,on:(String)->Unit){OutlinedTextField(v,on,label={Text(label)},Modifier.fillMaxWidth().padding(vertical=4.dp))}
