const {chromium}=require('playwright-core');
(async()=>{
 const browser=await chromium.launch({channel:'chrome',headless:true,args:['--no-sandbox']});
 try{
   const page=await browser.newPage();page.setDefaultTimeout(10000);
   await page.goto(process.argv[2]);await page.getByText('Added from Android',{exact:true}).waitFor();
   await page.getByRole('checkbox',{name:'Complete Added from Android'}).check();
   await page.getByRole('textbox',{name:'New task'}).fill('Added from Chrome');
   await page.getByRole('button',{name:'Add',exact:true}).click();
   await page.getByText('Added from Chrome',{exact:true}).waitFor();await page.reload();
   await page.getByText('Added from Chrome',{exact:true}).waitFor();
   if(!await page.getByRole('checkbox',{name:'Complete Added from Android'}).isChecked())throw Error('Completion was not persisted');
 }finally{await browser.close()}
})().catch(e=>{console.error(e);process.exitCode=1});
