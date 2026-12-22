  private fun walk(d:DocumentFile?,out:MutableList<Uri>){d?:return
   for(f in d.listFiles()){
    if(f.isDirectory)walk(f,out)
    else{val n=f.name?.lowercase()?:""
     if(f.type?.startsWith("image/")==true||n.endsWith(".jpg")||n.endsWith(".jpeg")||n.endsWith(".png")||n.endsWith(".webp")||n.endsWith(".bmp")||n.endsWith(".heic"))out.add(f.uri)}}}
