# 书循 · 校园教材与图书借阅预约平台


**简介**:书循 · 校园教材与图书借阅预约平台


**HOST**:http://127.0.0.1:8080


**联系人**:


**Version**:1.0.0


**接口路径**:/v3/api-docs


[TOC]






# 02 书目、馆藏与课程


## 更新图书分类


**接口地址**:`/api/categories/{id}`


**请求方式**:`PUT`


**请求数据类型**:`application/x-www-form-urlencoded,application/json`


**响应数据类型**:`*/*`


**接口描述**:<p>允许角色为 ADMIN。</p>



**请求示例**:


```javascript
{
  "name": ""
}
```


**请求参数**:


| 参数名称 | 参数说明 | 请求类型    | 是否必须 | 数据类型 | schema |
| -------- | -------- | ----- | -------- | -------- | ------ |
|id||path|true|integer(int64)||
|categoryInput|CategoryInput|body|true|CategoryInput|CategoryInput|
|&emsp;&emsp;name|||true|string||


**响应状态**:


| 状态码 | 说明 | schema |
| -------- | -------- | ----- | 
|200|OK|ResultVoid|


**响应参数**:


| 参数名称 | 参数说明 | 类型 | schema |
| -------- | -------- | ----- |----- | 
|code||string||
|message||string||
|data||string||


**响应示例**:
```javascript
{
	"code": "",
	"message": "",
	"data": {}
}
```


## 书目详情及可借副本数量


**接口地址**:`/api/books/{id}`


**请求方式**:`GET`


**请求数据类型**:`application/x-www-form-urlencoded`


**响应数据类型**:`*/*`


**接口描述**:


**请求参数**:


| 参数名称 | 参数说明 | 请求类型    | 是否必须 | 数据类型 | schema |
| -------- | -------- | ----- | -------- | -------- | ------ |
|id||path|true|integer(int64)||


**响应状态**:


| 状态码 | 说明 | schema |
| -------- | -------- | ----- | 
|200|OK|ResultBookView|


**响应参数**:


| 参数名称 | 参数说明 | 类型 | schema |
| -------- | -------- | ----- |----- | 
|code||string||
|message||string||
|data||BookView|BookView|
|&emsp;&emsp;id||integer(int64)||
|&emsp;&emsp;categoryId||integer(int64)||
|&emsp;&emsp;categoryName||string||
|&emsp;&emsp;isbn||string||
|&emsp;&emsp;title||string||
|&emsp;&emsp;author||string||
|&emsp;&emsp;publisher||string||
|&emsp;&emsp;edition||string||
|&emsp;&emsp;kind||string||
|&emsp;&emsp;price||number||
|&emsp;&emsp;description||string||
|&emsp;&emsp;enabled||boolean||
|&emsp;&emsp;totalCopies||integer(int32)||
|&emsp;&emsp;availableCopies||integer(int32)||


**响应示例**:
```javascript
{
	"code": "",
	"message": "",
	"data": {
		"id": 0,
		"categoryId": 0,
		"categoryName": "",
		"isbn": "",
		"title": "",
		"author": "",
		"publisher": "",
		"edition": "",
		"kind": "",
		"price": 0,
		"description": "",
		"enabled": true,
		"totalCopies": 0,
		"availableCopies": 0
	}
}
```


## 更新书目信息


**接口地址**:`/api/books/{id}`


**请求方式**:`PUT`


**请求数据类型**:`application/x-www-form-urlencoded,application/json`


**响应数据类型**:`*/*`


**接口描述**:<p>允许角色为 LIBRARIAN、ADMIN。</p>



**请求示例**:


```javascript
{
  "categoryId": 0,
  "isbn": "",
  "title": "",
  "author": "",
  "publisher": "",
  "edition": "",
  "kind": "",
  "price": 0,
  "description": ""
}
```


**请求参数**:


| 参数名称 | 参数说明 | 请求类型    | 是否必须 | 数据类型 | schema |
| -------- | -------- | ----- | -------- | -------- | ------ |
|id||path|true|integer(int64)||
|bookInput|BookInput|body|true|BookInput|BookInput|
|&emsp;&emsp;categoryId|||true|integer(int64)||
|&emsp;&emsp;isbn|||true|string||
|&emsp;&emsp;title|||true|string||
|&emsp;&emsp;author|||true|string||
|&emsp;&emsp;publisher|||true|string||
|&emsp;&emsp;edition|||true|string||
|&emsp;&emsp;kind|||true|string||
|&emsp;&emsp;price|||true|number||
|&emsp;&emsp;description|||false|string||


**响应状态**:


| 状态码 | 说明 | schema |
| -------- | -------- | ----- | 
|200|OK|ResultBook|


**响应参数**:


| 参数名称 | 参数说明 | 类型 | schema |
| -------- | -------- | ----- |----- | 
|code||string||
|message||string||
|data||Book|Book|
|&emsp;&emsp;id||integer(int64)||
|&emsp;&emsp;categoryId||integer(int64)||
|&emsp;&emsp;isbn||string||
|&emsp;&emsp;title||string||
|&emsp;&emsp;author||string||
|&emsp;&emsp;publisher||string||
|&emsp;&emsp;edition||string||
|&emsp;&emsp;kind||string||
|&emsp;&emsp;price||number||
|&emsp;&emsp;description||string||
|&emsp;&emsp;enabled||boolean||


**响应示例**:
```javascript
{
	"code": "",
	"message": "",
	"data": {
		"id": 0,
		"categoryId": 0,
		"isbn": "",
		"title": "",
		"author": "",
		"publisher": "",
		"edition": "",
		"kind": "",
		"price": 0,
		"description": "",
		"enabled": true
	}
}
```


## 查询课程列表


**接口地址**:`/api/courses`


**请求方式**:`GET`


**请求数据类型**:`application/x-www-form-urlencoded`


**响应数据类型**:`*/*`


**接口描述**:


**请求参数**:


暂无


**响应状态**:


| 状态码 | 说明 | schema |
| -------- | -------- | ----- | 
|200|OK|ResultListCourse|


**响应参数**:


| 参数名称 | 参数说明 | 类型 | schema |
| -------- | -------- | ----- |----- | 
|code||string||
|message||string||
|data||array|Course|
|&emsp;&emsp;id||integer(int64)||
|&emsp;&emsp;code||string||
|&emsp;&emsp;name||string||
|&emsp;&emsp;major||string||
|&emsp;&emsp;semester||string||


**响应示例**:
```javascript
{
	"code": "",
	"message": "",
	"data": [
		{
			"id": 0,
			"code": "",
			"name": "",
			"major": "",
			"semester": ""
		}
	]
}
```


## 新增课程


**接口地址**:`/api/courses`


**请求方式**:`POST`


**请求数据类型**:`application/x-www-form-urlencoded,application/json`


**响应数据类型**:`*/*`


**接口描述**:<p>允许角色为 LIBRARIAN、ADMIN。</p>



**请求示例**:


```javascript
{
  "code": "",
  "name": "",
  "major": "",
  "semester": ""
}
```


**请求参数**:


| 参数名称 | 参数说明 | 请求类型    | 是否必须 | 数据类型 | schema |
| -------- | -------- | ----- | -------- | -------- | ------ |
|courseInput|CourseInput|body|true|CourseInput|CourseInput|
|&emsp;&emsp;code|||true|string||
|&emsp;&emsp;name|||true|string||
|&emsp;&emsp;major|||true|string||
|&emsp;&emsp;semester|||true|string||


**响应状态**:


| 状态码 | 说明 | schema |
| -------- | -------- | ----- | 
|200|OK|ResultCourse|


**响应参数**:


| 参数名称 | 参数说明 | 类型 | schema |
| -------- | -------- | ----- |----- | 
|code||string||
|message||string||
|data||Course|Course|
|&emsp;&emsp;id||integer(int64)||
|&emsp;&emsp;code||string||
|&emsp;&emsp;name||string||
|&emsp;&emsp;major||string||
|&emsp;&emsp;semester||string||


**响应示例**:
```javascript
{
	"code": "",
	"message": "",
	"data": {
		"id": 0,
		"code": "",
		"name": "",
		"major": "",
		"semester": ""
	}
}
```


## 关联课程教材


**接口地址**:`/api/courses/{id}/books`


**请求方式**:`POST`


**请求数据类型**:`application/x-www-form-urlencoded,application/json`


**响应数据类型**:`*/*`


**接口描述**:<p>允许角色为 LIBRARIAN、ADMIN。</p>



**请求示例**:


```javascript
{
  "bookId": 0
}
```


**请求参数**:


| 参数名称 | 参数说明 | 请求类型    | 是否必须 | 数据类型 | schema |
| -------- | -------- | ----- | -------- | -------- | ------ |
|id||path|true|integer(int64)||
|linkBook|LinkBook|body|true|LinkBook|LinkBook|
|&emsp;&emsp;bookId|||true|integer(int64)||


**响应状态**:


| 状态码 | 说明 | schema |
| -------- | -------- | ----- | 
|200|OK|ResultVoid|


**响应参数**:


| 参数名称 | 参数说明 | 类型 | schema |
| -------- | -------- | ----- |----- | 
|code||string||
|message||string||
|data||string||


**响应示例**:
```javascript
{
	"code": "",
	"message": "",
	"data": {}
}
```


## 报废空闲副本


**接口地址**:`/api/copies/{id}/retire`


**请求方式**:`POST`


**请求数据类型**:`application/x-www-form-urlencoded`


**响应数据类型**:`*/*`


**接口描述**:<p>允许角色为 LIBRARIAN、ADMIN。</p>



**请求参数**:


| 参数名称 | 参数说明 | 请求类型    | 是否必须 | 数据类型 | schema |
| -------- | -------- | ----- | -------- | -------- | ------ |
|id||path|true|integer(int64)||


**响应状态**:


| 状态码 | 说明 | schema |
| -------- | -------- | ----- | 
|200|OK|ResultVoid|


**响应参数**:


| 参数名称 | 参数说明 | 类型 | schema |
| -------- | -------- | ----- |----- | 
|code||string||
|message||string||
|data||string||


**响应示例**:
```javascript
{
	"code": "",
	"message": "",
	"data": {}
}
```


## 完成副本维修


**接口地址**:`/api/copies/{id}/repair-completion`


**请求方式**:`POST`


**请求数据类型**:`application/x-www-form-urlencoded`


**响应数据类型**:`*/*`


**接口描述**:<p>允许角色为 LIBRARIAN、ADMIN。</p>



**请求参数**:


| 参数名称 | 参数说明 | 请求类型    | 是否必须 | 数据类型 | schema |
| -------- | -------- | ----- | -------- | -------- | ------ |
|id||path|true|integer(int64)||


**响应状态**:


| 状态码 | 说明 | schema |
| -------- | -------- | ----- | 
|200|OK|ResultVoid|


**响应参数**:


| 参数名称 | 参数说明 | 类型 | schema |
| -------- | -------- | ----- |----- | 
|code||string||
|message||string||
|data||string||


**响应示例**:
```javascript
{
	"code": "",
	"message": "",
	"data": {}
}
```


## 查询图书分类


**接口地址**:`/api/categories`


**请求方式**:`GET`


**请求数据类型**:`application/x-www-form-urlencoded`


**响应数据类型**:`*/*`


**接口描述**:


**请求参数**:


暂无


**响应状态**:


| 状态码 | 说明 | schema |
| -------- | -------- | ----- | 
|200|OK|ResultListCategory|


**响应参数**:


| 参数名称 | 参数说明 | 类型 | schema |
| -------- | -------- | ----- |----- | 
|code||string||
|message||string||
|data||array|Category|
|&emsp;&emsp;id||integer(int64)||
|&emsp;&emsp;name||string||


**响应示例**:
```javascript
{
	"code": "",
	"message": "",
	"data": [
		{
			"id": 0,
			"name": ""
		}
	]
}
```


## 新增图书分类


**接口地址**:`/api/categories`


**请求方式**:`POST`


**请求数据类型**:`application/x-www-form-urlencoded,application/json`


**响应数据类型**:`*/*`


**接口描述**:<p>允许角色为 ADMIN。</p>



**请求示例**:


```javascript
{
  "name": ""
}
```


**请求参数**:


| 参数名称 | 参数说明 | 请求类型    | 是否必须 | 数据类型 | schema |
| -------- | -------- | ----- | -------- | -------- | ------ |
|categoryInput|CategoryInput|body|true|CategoryInput|CategoryInput|
|&emsp;&emsp;name|||true|string||


**响应状态**:


| 状态码 | 说明 | schema |
| -------- | -------- | ----- | 
|200|OK|ResultCategory|


**响应参数**:


| 参数名称 | 参数说明 | 类型 | schema |
| -------- | -------- | ----- |----- | 
|code||string||
|message||string||
|data||Category|Category|
|&emsp;&emsp;id||integer(int64)||
|&emsp;&emsp;name||string||


**响应示例**:
```javascript
{
	"code": "",
	"message": "",
	"data": {
		"id": 0,
		"name": ""
	}
}
```


## 书目多条件分页查询


**接口地址**:`/api/books`


**请求方式**:`GET`


**请求数据类型**:`application/x-www-form-urlencoded`


**响应数据类型**:`*/*`


**接口描述**:


**请求参数**:


| 参数名称 | 参数说明 | 请求类型    | 是否必须 | 数据类型 | schema |
| -------- | -------- | ----- | -------- | -------- | ------ |
|q||query|false|string||
|categoryId||query|false|integer(int64)||
|kind||query|false|string||
|courseId||query|false|integer(int64)||
|page||query|false|integer(int32)||
|size||query|false|integer(int32)||


**响应状态**:


| 状态码 | 说明 | schema |
| -------- | -------- | ----- | 
|200|OK|ResultPageViewBookView|


**响应参数**:


| 参数名称 | 参数说明 | 类型 | schema |
| -------- | -------- | ----- |----- | 
|code||string||
|message||string||
|data||PageViewBookView|PageViewBookView|
|&emsp;&emsp;total||integer(int64)||
|&emsp;&emsp;page||integer(int32)||
|&emsp;&emsp;size||integer(int32)||
|&emsp;&emsp;records||array|BookView|
|&emsp;&emsp;&emsp;&emsp;id||integer(int64)||
|&emsp;&emsp;&emsp;&emsp;categoryId||integer(int64)||
|&emsp;&emsp;&emsp;&emsp;categoryName||string||
|&emsp;&emsp;&emsp;&emsp;isbn||string||
|&emsp;&emsp;&emsp;&emsp;title||string||
|&emsp;&emsp;&emsp;&emsp;author||string||
|&emsp;&emsp;&emsp;&emsp;publisher||string||
|&emsp;&emsp;&emsp;&emsp;edition||string||
|&emsp;&emsp;&emsp;&emsp;kind||string||
|&emsp;&emsp;&emsp;&emsp;price||number||
|&emsp;&emsp;&emsp;&emsp;description||string||
|&emsp;&emsp;&emsp;&emsp;enabled||boolean||
|&emsp;&emsp;&emsp;&emsp;totalCopies||integer(int32)||
|&emsp;&emsp;&emsp;&emsp;availableCopies||integer(int32)||


**响应示例**:
```javascript
{
	"code": "",
	"message": "",
	"data": {
		"total": 0,
		"page": 0,
		"size": 0,
		"records": [
			{
				"id": 0,
				"categoryId": 0,
				"categoryName": "",
				"isbn": "",
				"title": "",
				"author": "",
				"publisher": "",
				"edition": "",
				"kind": "",
				"price": 0,
				"description": "",
				"enabled": true,
				"totalCopies": 0,
				"availableCopies": 0
			}
		]
	}
}
```


## 新增书目


**接口地址**:`/api/books`


**请求方式**:`POST`


**请求数据类型**:`application/x-www-form-urlencoded,application/json`


**响应数据类型**:`*/*`


**接口描述**:<p>允许角色为 LIBRARIAN、ADMIN。</p>



**请求示例**:


```javascript
{
  "categoryId": 0,
  "isbn": "",
  "title": "",
  "author": "",
  "publisher": "",
  "edition": "",
  "kind": "",
  "price": 0,
  "description": ""
}
```


**请求参数**:


| 参数名称 | 参数说明 | 请求类型    | 是否必须 | 数据类型 | schema |
| -------- | -------- | ----- | -------- | -------- | ------ |
|bookInput|BookInput|body|true|BookInput|BookInput|
|&emsp;&emsp;categoryId|||true|integer(int64)||
|&emsp;&emsp;isbn|||true|string||
|&emsp;&emsp;title|||true|string||
|&emsp;&emsp;author|||true|string||
|&emsp;&emsp;publisher|||true|string||
|&emsp;&emsp;edition|||true|string||
|&emsp;&emsp;kind|||true|string||
|&emsp;&emsp;price|||true|number||
|&emsp;&emsp;description|||false|string||


**响应状态**:


| 状态码 | 说明 | schema |
| -------- | -------- | ----- | 
|200|OK|ResultBook|


**响应参数**:


| 参数名称 | 参数说明 | 类型 | schema |
| -------- | -------- | ----- |----- | 
|code||string||
|message||string||
|data||Book|Book|
|&emsp;&emsp;id||integer(int64)||
|&emsp;&emsp;categoryId||integer(int64)||
|&emsp;&emsp;isbn||string||
|&emsp;&emsp;title||string||
|&emsp;&emsp;author||string||
|&emsp;&emsp;publisher||string||
|&emsp;&emsp;edition||string||
|&emsp;&emsp;kind||string||
|&emsp;&emsp;price||number||
|&emsp;&emsp;description||string||
|&emsp;&emsp;enabled||boolean||


**响应示例**:
```javascript
{
	"code": "",
	"message": "",
	"data": {
		"id": 0,
		"categoryId": 0,
		"isbn": "",
		"title": "",
		"author": "",
		"publisher": "",
		"edition": "",
		"kind": "",
		"price": 0,
		"description": "",
		"enabled": true
	}
}
```


## 查看馆藏副本与位置


**接口地址**:`/api/books/{id}/copies`


**请求方式**:`GET`


**请求数据类型**:`application/x-www-form-urlencoded`


**响应数据类型**:`*/*`


**接口描述**:


**请求参数**:


| 参数名称 | 参数说明 | 请求类型    | 是否必须 | 数据类型 | schema |
| -------- | -------- | ----- | -------- | -------- | ------ |
|id||path|true|integer(int64)||


**响应状态**:


| 状态码 | 说明 | schema |
| -------- | -------- | ----- | 
|200|OK|ResultListBookCopy|


**响应参数**:


| 参数名称 | 参数说明 | 类型 | schema |
| -------- | -------- | ----- |----- | 
|code||string||
|message||string||
|data||array|BookCopy|
|&emsp;&emsp;id||integer(int64)||
|&emsp;&emsp;bookId||integer(int64)||
|&emsp;&emsp;barcode||string||
|&emsp;&emsp;location||string||
|&emsp;&emsp;status||string||


**响应示例**:
```javascript
{
	"code": "",
	"message": "",
	"data": [
		{
			"id": 0,
			"bookId": 0,
			"barcode": "",
			"location": "",
			"status": ""
		}
	]
}
```


## 登记实物副本


**接口地址**:`/api/books/{id}/copies`


**请求方式**:`POST`


**请求数据类型**:`application/x-www-form-urlencoded,application/json`


**响应数据类型**:`*/*`


**接口描述**:<p>允许角色为 LIBRARIAN、ADMIN。</p>



**请求示例**:


```javascript
{
  "barcode": "",
  "location": ""
}
```


**请求参数**:


| 参数名称 | 参数说明 | 请求类型    | 是否必须 | 数据类型 | schema |
| -------- | -------- | ----- | -------- | -------- | ------ |
|id||path|true|integer(int64)||
|copyInput|CopyInput|body|true|CopyInput|CopyInput|
|&emsp;&emsp;barcode|||true|string||
|&emsp;&emsp;location|||true|string||


**响应状态**:


| 状态码 | 说明 | schema |
| -------- | -------- | ----- | 
|200|OK|ResultBookCopy|


**响应参数**:


| 参数名称 | 参数说明 | 类型 | schema |
| -------- | -------- | ----- |----- | 
|code||string||
|message||string||
|data||BookCopy|BookCopy|
|&emsp;&emsp;id||integer(int64)||
|&emsp;&emsp;bookId||integer(int64)||
|&emsp;&emsp;barcode||string||
|&emsp;&emsp;location||string||
|&emsp;&emsp;status||string||


**响应示例**:
```javascript
{
	"code": "",
	"message": "",
	"data": {
		"id": 0,
		"bookId": 0,
		"barcode": "",
		"location": "",
		"status": ""
	}
}
```


## 上架或下架书目


**接口地址**:`/api/books/{id}/availability`


**请求方式**:`PATCH`


**请求数据类型**:`application/x-www-form-urlencoded,application/json`


**响应数据类型**:`*/*`


**接口描述**:<p>允许角色为 LIBRARIAN、ADMIN。</p>



**请求示例**:


```javascript
{
  "enabled": true
}
```


**请求参数**:


| 参数名称 | 参数说明 | 请求类型    | 是否必须 | 数据类型 | schema |
| -------- | -------- | ----- | -------- | -------- | ------ |
|id||path|true|integer(int64)||
|enabled|Enabled|body|true|Enabled|Enabled|
|&emsp;&emsp;enabled|||true|boolean||


**响应状态**:


| 状态码 | 说明 | schema |
| -------- | -------- | ----- | 
|200|OK|ResultVoid|


**响应参数**:


| 参数名称 | 参数说明 | 类型 | schema |
| -------- | -------- | ----- |----- | 
|code||string||
|message||string||
|data||string||


**响应示例**:
```javascript
{
	"code": "",
	"message": "",
	"data": {}
}
```


## 解除课程教材关联


**接口地址**:`/api/courses/{id}/books/{bookId}`


**请求方式**:`DELETE`


**请求数据类型**:`application/x-www-form-urlencoded`


**响应数据类型**:`*/*`


**接口描述**:<p>允许角色为 LIBRARIAN、ADMIN。</p>



**请求参数**:


| 参数名称 | 参数说明 | 请求类型    | 是否必须 | 数据类型 | schema |
| -------- | -------- | ----- | -------- | -------- | ------ |
|id||path|true|integer(int64)||
|bookId||path|true|integer(int64)||


**响应状态**:


| 状态码 | 说明 | schema |
| -------- | -------- | ----- | 
|200|OK|ResultVoid|


**响应参数**:


| 参数名称 | 参数说明 | 类型 | schema |
| -------- | -------- | ----- |----- | 
|code||string||
|message||string||
|data||string||


**响应示例**:
```javascript
{
	"code": "",
	"message": "",
	"data": {}
}
```


# 01 认证与账户


## 修改密码并使旧凭证失效


**接口地址**:`/api/auth/password`


**请求方式**:`PUT`


**请求数据类型**:`application/x-www-form-urlencoded,application/json`


**响应数据类型**:`*/*`


**接口描述**:


**请求示例**:


```javascript
{
  "oldPassword": "",
  "newPassword": ""
}
```


**请求参数**:


| 参数名称 | 参数说明 | 请求类型    | 是否必须 | 数据类型 | schema |
| -------- | -------- | ----- | -------- | -------- | ------ |
|password|Password|body|true|Password|Password|
|&emsp;&emsp;oldPassword|||true|string||
|&emsp;&emsp;newPassword|||true|string||


**响应状态**:


| 状态码 | 说明 | schema |
| -------- | -------- | ----- | 
|200|OK|ResultVoid|


**响应参数**:


| 参数名称 | 参数说明 | 类型 | schema |
| -------- | -------- | ----- |----- | 
|code||string||
|message||string||
|data||string||


**响应示例**:
```javascript
{
	"code": "",
	"message": "",
	"data": {}
}
```


## 注册学生账号


**接口地址**:`/api/auth/register`


**请求方式**:`POST`


**请求数据类型**:`application/x-www-form-urlencoded,application/json`


**响应数据类型**:`*/*`


**接口描述**:


**请求示例**:


```javascript
{
  "username": "",
  "password": "",
  "displayName": ""
}
```


**请求参数**:


| 参数名称 | 参数说明 | 请求类型    | 是否必须 | 数据类型 | schema |
| -------- | -------- | ----- | -------- | -------- | ------ |
|register|Register|body|true|Register|Register|
|&emsp;&emsp;username|||true|string||
|&emsp;&emsp;password|||true|string||
|&emsp;&emsp;displayName|||true|string||


**响应状态**:


| 状态码 | 说明 | schema |
| -------- | -------- | ----- | 
|200|OK|ResultUserView|


**响应参数**:


| 参数名称 | 参数说明 | 类型 | schema |
| -------- | -------- | ----- |----- | 
|code||string||
|message||string||
|data||UserView|UserView|
|&emsp;&emsp;id||integer(int64)||
|&emsp;&emsp;username||string||
|&emsp;&emsp;displayName||string||
|&emsp;&emsp;role||string||
|&emsp;&emsp;enabled||boolean||


**响应示例**:
```javascript
{
	"code": "",
	"message": "",
	"data": {
		"id": 0,
		"username": "",
		"displayName": "",
		"role": "",
		"enabled": true
	}
}
```


## 退出并使该用户全部旧凭证失效


**接口地址**:`/api/auth/logout`


**请求方式**:`POST`


**请求数据类型**:`application/x-www-form-urlencoded`


**响应数据类型**:`*/*`


**接口描述**:


**请求参数**:


暂无


**响应状态**:


| 状态码 | 说明 | schema |
| -------- | -------- | ----- | 
|200|OK|ResultVoid|


**响应参数**:


| 参数名称 | 参数说明 | 类型 | schema |
| -------- | -------- | ----- |----- | 
|code||string||
|message||string||
|data||string||


**响应示例**:
```javascript
{
	"code": "",
	"message": "",
	"data": {}
}
```


## 登录获取 JWT


**接口地址**:`/api/auth/login`


**请求方式**:`POST`


**请求数据类型**:`application/x-www-form-urlencoded,application/json`


**响应数据类型**:`*/*`


**接口描述**:


**请求示例**:


```javascript
{
  "username": "",
  "password": ""
}
```


**请求参数**:


| 参数名称 | 参数说明 | 请求类型    | 是否必须 | 数据类型 | schema |
| -------- | -------- | ----- | -------- | -------- | ------ |
|login|Login|body|true|Login|Login|
|&emsp;&emsp;username|||true|string||
|&emsp;&emsp;password|||true|string||


**响应状态**:


| 状态码 | 说明 | schema |
| -------- | -------- | ----- | 
|200|OK|ResultLoginView|


**响应参数**:


| 参数名称 | 参数说明 | 类型 | schema |
| -------- | -------- | ----- |----- | 
|code||string||
|message||string||
|data||LoginView|LoginView|
|&emsp;&emsp;token||string||
|&emsp;&emsp;tokenType||string||
|&emsp;&emsp;expiresIn||integer(int64)||
|&emsp;&emsp;user||UserView|UserView|
|&emsp;&emsp;&emsp;&emsp;id||integer(int64)||
|&emsp;&emsp;&emsp;&emsp;username||string||
|&emsp;&emsp;&emsp;&emsp;displayName||string||
|&emsp;&emsp;&emsp;&emsp;role||string||
|&emsp;&emsp;&emsp;&emsp;enabled||boolean||


**响应示例**:
```javascript
{
	"code": "",
	"message": "",
	"data": {
		"token": "",
		"tokenType": "",
		"expiresIn": 0,
		"user": {
			"id": 0,
			"username": "",
			"displayName": "",
			"role": "",
			"enabled": true
		}
	}
}
```


## 获取当前用户


**接口地址**:`/api/auth/me`


**请求方式**:`GET`


**请求数据类型**:`application/x-www-form-urlencoded`


**响应数据类型**:`*/*`


**接口描述**:


**请求参数**:


暂无


**响应状态**:


| 状态码 | 说明 | schema |
| -------- | -------- | ----- | 
|200|OK|ResultUserView|


**响应参数**:


| 参数名称 | 参数说明 | 类型 | schema |
| -------- | -------- | ----- |----- | 
|code||string||
|message||string||
|data||UserView|UserView|
|&emsp;&emsp;id||integer(int64)||
|&emsp;&emsp;username||string||
|&emsp;&emsp;displayName||string||
|&emsp;&emsp;role||string||
|&emsp;&emsp;enabled||boolean||


**响应示例**:
```javascript
{
	"code": "",
	"message": "",
	"data": {
		"id": 0,
		"username": "",
		"displayName": "",
		"role": "",
		"enabled": true
	}
}
```


# 03 预约与借还流程


## 关联查询预约、书目、学生与借阅信息


**接口地址**:`/api/reservations`


**请求方式**:`GET`


**请求数据类型**:`application/x-www-form-urlencoded`


**响应数据类型**:`*/*`


**接口描述**:<p>q 可输入书名、读者名、实物条码或 SX- 单号。overdue 与 unresolved 分别筛选逾期借阅和待处理异常。学生只可见本人单据。</p>



**请求参数**:


| 参数名称 | 参数说明 | 请求类型    | 是否必须 | 数据类型 | schema |
| -------- | -------- | ----- | -------- | -------- | ------ |
|status||query|false|string||
|q||query|false|string||
|overdue||query|false|boolean||
|unresolved||query|false|boolean||
|page||query|false|integer(int32)||
|size||query|false|integer(int32)||


**响应状态**:


| 状态码 | 说明 | schema |
| -------- | -------- | ----- | 
|200|OK|ResultPageViewReservationView|


**响应参数**:


| 参数名称 | 参数说明 | 类型 | schema |
| -------- | -------- | ----- |----- | 
|code||string||
|message||string||
|data||PageViewReservationView|PageViewReservationView|
|&emsp;&emsp;total||integer(int64)||
|&emsp;&emsp;page||integer(int32)||
|&emsp;&emsp;size||integer(int32)||
|&emsp;&emsp;records||array|ReservationView|
|&emsp;&emsp;&emsp;&emsp;id||integer(int64)||
|&emsp;&emsp;&emsp;&emsp;userId||integer(int64)||
|&emsp;&emsp;&emsp;&emsp;bookId||integer(int64)||
|&emsp;&emsp;&emsp;&emsp;copyId||integer(int64)||
|&emsp;&emsp;&emsp;&emsp;displayName||string||
|&emsp;&emsp;&emsp;&emsp;title||string||
|&emsp;&emsp;&emsp;&emsp;barcode||string||
|&emsp;&emsp;&emsp;&emsp;location||string||
|&emsp;&emsp;&emsp;&emsp;openIncidents||integer(int32)||
|&emsp;&emsp;&emsp;&emsp;status||string||
|&emsp;&emsp;&emsp;&emsp;note||string||
|&emsp;&emsp;&emsp;&emsp;pickupDeadline||string(date-time)||
|&emsp;&emsp;&emsp;&emsp;createdAt||string(date-time)||
|&emsp;&emsp;&emsp;&emsp;borrowedAt||string(date-time)||
|&emsp;&emsp;&emsp;&emsp;dueAt||string(date-time)||
|&emsp;&emsp;&emsp;&emsp;returnedAt||string(date-time)||
|&emsp;&emsp;&emsp;&emsp;overdue||boolean||


**响应示例**:
```javascript
{
	"code": "",
	"message": "",
	"data": {
		"total": 0,
		"page": 0,
		"size": 0,
		"records": [
			{
				"id": 0,
				"userId": 0,
				"bookId": 0,
				"copyId": 0,
				"displayName": "",
				"title": "",
				"barcode": "",
				"location": "",
				"openIncidents": 0,
				"status": "",
				"note": "",
				"pickupDeadline": "",
				"createdAt": "",
				"borrowedAt": "",
				"dueAt": "",
				"returnedAt": "",
				"overdue": true
			}
		]
	}
}
```


## 提交预约（支持幂等键）


**接口地址**:`/api/reservations`


**请求方式**:`POST`


**请求数据类型**:`application/x-www-form-urlencoded,application/json`


**响应数据类型**:`*/*`


**接口描述**:<p>允许角色为 STUDENT。</p>



**请求示例**:


```javascript
{
  "bookId": 0,
  "note": ""
}
```


**请求参数**:


| 参数名称 | 参数说明 | 请求类型    | 是否必须 | 数据类型 | schema |
| -------- | -------- | ----- | -------- | -------- | ------ |
|Idempotency-Key||header|true|string||
|reserve|Reserve|body|true|Reserve|Reserve|
|&emsp;&emsp;bookId|||true|integer(int64)||
|&emsp;&emsp;note|||false|string||


**响应状态**:


| 状态码 | 说明 | schema |
| -------- | -------- | ----- | 
|200|OK|ResultReservation|


**响应参数**:


| 参数名称 | 参数说明 | 类型 | schema |
| -------- | -------- | ----- |----- | 
|code||string||
|message||string||
|data||Reservation|Reservation|
|&emsp;&emsp;id||integer(int64)||
|&emsp;&emsp;userId||integer(int64)||
|&emsp;&emsp;bookId||integer(int64)||
|&emsp;&emsp;copyId||integer(int64)||
|&emsp;&emsp;status||string||
|&emsp;&emsp;requestKey||string||
|&emsp;&emsp;note||string||
|&emsp;&emsp;pickupDeadline||string(date-time)||
|&emsp;&emsp;createdAt||string(date-time)||
|&emsp;&emsp;updatedAt||string(date-time)||


**响应示例**:
```javascript
{
	"code": "",
	"message": "",
	"data": {
		"id": 0,
		"userId": 0,
		"bookId": 0,
		"copyId": 0,
		"status": "",
		"requestKey": "",
		"note": "",
		"pickupDeadline": "",
		"createdAt": "",
		"updatedAt": ""
	}
}
```


## 归还验收并计算模拟逾期处罚


**接口地址**:`/api/reservations/{id}/return`


**请求方式**:`POST`


**请求数据类型**:`application/x-www-form-urlencoded`


**响应数据类型**:`*/*`


**接口描述**:<p>允许角色为 LIBRARIAN、ADMIN。</p>



**请求参数**:


| 参数名称 | 参数说明 | 请求类型    | 是否必须 | 数据类型 | schema |
| -------- | -------- | ----- | -------- | -------- | ------ |
|id||path|true|integer(int64)||


**响应状态**:


| 状态码 | 说明 | schema |
| -------- | -------- | ----- | 
|200|OK|ResultVoid|


**响应参数**:


| 参数名称 | 参数说明 | 类型 | schema |
| -------- | -------- | ----- |----- | 
|code||string||
|message||string||
|data||string||


**响应示例**:
```javascript
{
	"code": "",
	"message": "",
	"data": {}
}
```


## 驳回申请并记录原因


**接口地址**:`/api/reservations/{id}/rejection`


**请求方式**:`POST`


**请求数据类型**:`application/x-www-form-urlencoded,application/json`


**响应数据类型**:`*/*`


**接口描述**:<p>允许角色为 LIBRARIAN、ADMIN。</p>



**请求示例**:


```javascript
{
  "remark": ""
}
```


**请求参数**:


| 参数名称 | 参数说明 | 请求类型    | 是否必须 | 数据类型 | schema |
| -------- | -------- | ----- | -------- | -------- | ------ |
|id||path|true|integer(int64)||
|remark|Remark|body|true|Remark|Remark|
|&emsp;&emsp;remark|||true|string||


**响应状态**:


| 状态码 | 说明 | schema |
| -------- | -------- | ----- | 
|200|OK|ResultVoid|


**响应参数**:


| 参数名称 | 参数说明 | 类型 | schema |
| -------- | -------- | ----- |----- | 
|code||string||
|message||string||
|data||string||


**响应示例**:
```javascript
{
	"code": "",
	"message": "",
	"data": {}
}
```


## 登记遗失或损坏异常


**接口地址**:`/api/reservations/{id}/incidents`


**请求方式**:`POST`


**请求数据类型**:`application/x-www-form-urlencoded,application/json`


**响应数据类型**:`*/*`


**接口描述**:


**请求示例**:


```javascript
{
  "type": "",
  "reason": ""
}
```


**请求参数**:


| 参数名称 | 参数说明 | 请求类型    | 是否必须 | 数据类型 | schema |
| -------- | -------- | ----- | -------- | -------- | ------ |
|id||path|true|integer(int64)||
|incidentInput|IncidentInput|body|true|IncidentInput|IncidentInput|
|&emsp;&emsp;type|||true|string||
|&emsp;&emsp;reason|||true|string||


**响应状态**:


| 状态码 | 说明 | schema |
| -------- | -------- | ----- | 
|200|OK|ResultIncident|


**响应参数**:


| 参数名称 | 参数说明 | 类型 | schema |
| -------- | -------- | ----- |----- | 
|code||string||
|message||string||
|data||Incident|Incident|
|&emsp;&emsp;id||integer(int64)||
|&emsp;&emsp;reservationId||integer(int64)||
|&emsp;&emsp;type||string||
|&emsp;&emsp;status||string||
|&emsp;&emsp;amount||number||
|&emsp;&emsp;reason||string||
|&emsp;&emsp;handlerId||integer(int64)||
|&emsp;&emsp;resolution||string||
|&emsp;&emsp;createdAt||string(date-time)||
|&emsp;&emsp;resolvedAt||string(date-time)||


**响应示例**:
```javascript
{
	"code": "",
	"message": "",
	"data": {
		"id": 0,
		"reservationId": 0,
		"type": "",
		"status": "",
		"amount": 0,
		"reason": "",
		"handlerId": 0,
		"resolution": "",
		"createdAt": "",
		"resolvedAt": ""
	}
}
```


## 现场确认借出并创建借阅记录


**接口地址**:`/api/reservations/{id}/checkout`


**请求方式**:`POST`


**请求数据类型**:`application/x-www-form-urlencoded`


**响应数据类型**:`*/*`


**接口描述**:<p>允许角色为 LIBRARIAN、ADMIN。</p>



**请求参数**:


| 参数名称 | 参数说明 | 请求类型    | 是否必须 | 数据类型 | schema |
| -------- | -------- | ----- | -------- | -------- | ------ |
|id||path|true|integer(int64)||


**响应状态**:


| 状态码 | 说明 | schema |
| -------- | -------- | ----- | 
|200|OK|ResultVoid|


**响应参数**:


| 参数名称 | 参数说明 | 类型 | schema |
| -------- | -------- | ----- |----- | 
|code||string||
|message||string||
|data||string||


**响应示例**:
```javascript
{
	"code": "",
	"message": "",
	"data": {}
}
```


## 取消待审核或待领取预约


**接口地址**:`/api/reservations/{id}/cancellation`


**请求方式**:`POST`


**请求数据类型**:`application/x-www-form-urlencoded,application/json`


**响应数据类型**:`*/*`


**接口描述**:


**请求示例**:


```javascript
{
  "remark": ""
}
```


**请求参数**:


| 参数名称 | 参数说明 | 请求类型    | 是否必须 | 数据类型 | schema |
| -------- | -------- | ----- | -------- | -------- | ------ |
|id||path|true|integer(int64)||
|remark|Remark|body|true|Remark|Remark|
|&emsp;&emsp;remark|||true|string||


**响应状态**:


| 状态码 | 说明 | schema |
| -------- | -------- | ----- | 
|200|OK|ResultVoid|


**响应参数**:


| 参数名称 | 参数说明 | 类型 | schema |
| -------- | -------- | ----- |----- | 
|code||string||
|message||string||
|data||string||


**响应示例**:
```javascript
{
	"code": "",
	"message": "",
	"data": {}
}
```


## 异常已处理后归档业务单


**接口地址**:`/api/reservations/{id}/archive`


**请求方式**:`POST`


**请求数据类型**:`application/x-www-form-urlencoded`


**响应数据类型**:`*/*`


**接口描述**:<p>允许角色为 LIBRARIAN、ADMIN。</p>



**请求参数**:


| 参数名称 | 参数说明 | 请求类型    | 是否必须 | 数据类型 | schema |
| -------- | -------- | ----- | -------- | -------- | ------ |
|id||path|true|integer(int64)||


**响应状态**:


| 状态码 | 说明 | schema |
| -------- | -------- | ----- | 
|200|OK|ResultVoid|


**响应参数**:


| 参数名称 | 参数说明 | 类型 | schema |
| -------- | -------- | ----- |----- | 
|code||string||
|message||string||
|data||string||


**响应示例**:
```javascript
{
	"code": "",
	"message": "",
	"data": {}
}
```


## 审核通过并占用副本


**接口地址**:`/api/reservations/{id}/approval`


**请求方式**:`POST`


**请求数据类型**:`application/x-www-form-urlencoded`


**响应数据类型**:`*/*`


**接口描述**:<p>允许角色为 LIBRARIAN、ADMIN。</p>



**请求参数**:


| 参数名称 | 参数说明 | 请求类型    | 是否必须 | 数据类型 | schema |
| -------- | -------- | ----- | -------- | -------- | ------ |
|id||path|true|integer(int64)||


**响应状态**:


| 状态码 | 说明 | schema |
| -------- | -------- | ----- | 
|200|OK|ResultVoid|


**响应参数**:


| 参数名称 | 参数说明 | 类型 | schema |
| -------- | -------- | ----- |----- | 
|code||string||
|message||string||
|data||string||


**响应示例**:
```javascript
{
	"code": "",
	"message": "",
	"data": {}
}
```


## 登记异常处理结果（模拟处罚与赔偿）


**接口地址**:`/api/incidents/{id}/resolution`


**请求方式**:`POST`


**请求数据类型**:`application/x-www-form-urlencoded,application/json`


**响应数据类型**:`*/*`


**接口描述**:<p>允许角色为 LIBRARIAN、ADMIN。</p>



**请求示例**:


```javascript
{
  "remark": ""
}
```


**请求参数**:


| 参数名称 | 参数说明 | 请求类型    | 是否必须 | 数据类型 | schema |
| -------- | -------- | ----- | -------- | -------- | ------ |
|id||path|true|integer(int64)||
|resolution|Resolution|body|true|Resolution|Resolution|
|&emsp;&emsp;remark|||true|string||


**响应状态**:


| 状态码 | 说明 | schema |
| -------- | -------- | ----- | 
|200|OK|ResultVoid|


**响应参数**:


| 参数名称 | 参数说明 | 类型 | schema |
| -------- | -------- | ----- |----- | 
|code||string||
|message||string||
|data||string||


**响应示例**:
```javascript
{
	"code": "",
	"message": "",
	"data": {}
}
```


## 预约详情、状态时间线与异常记录


**接口地址**:`/api/reservations/{id}`


**请求方式**:`GET`


**请求数据类型**:`application/x-www-form-urlencoded`


**响应数据类型**:`*/*`


**接口描述**:


**请求参数**:


| 参数名称 | 参数说明 | 请求类型    | 是否必须 | 数据类型 | schema |
| -------- | -------- | ----- | -------- | -------- | ------ |
|id||path|true|integer(int64)||


**响应状态**:


| 状态码 | 说明 | schema |
| -------- | -------- | ----- | 
|200|OK|ResultReservationDetail|


**响应参数**:


| 参数名称 | 参数说明 | 类型 | schema |
| -------- | -------- | ----- |----- | 
|code||string||
|message||string||
|data||ReservationDetail|ReservationDetail|
|&emsp;&emsp;reservation||ReservationView|ReservationView|
|&emsp;&emsp;&emsp;&emsp;id||integer(int64)||
|&emsp;&emsp;&emsp;&emsp;userId||integer(int64)||
|&emsp;&emsp;&emsp;&emsp;bookId||integer(int64)||
|&emsp;&emsp;&emsp;&emsp;copyId||integer(int64)||
|&emsp;&emsp;&emsp;&emsp;displayName||string||
|&emsp;&emsp;&emsp;&emsp;title||string||
|&emsp;&emsp;&emsp;&emsp;barcode||string||
|&emsp;&emsp;&emsp;&emsp;location||string||
|&emsp;&emsp;&emsp;&emsp;openIncidents||integer(int32)||
|&emsp;&emsp;&emsp;&emsp;status||string||
|&emsp;&emsp;&emsp;&emsp;note||string||
|&emsp;&emsp;&emsp;&emsp;pickupDeadline||string(date-time)||
|&emsp;&emsp;&emsp;&emsp;createdAt||string(date-time)||
|&emsp;&emsp;&emsp;&emsp;borrowedAt||string(date-time)||
|&emsp;&emsp;&emsp;&emsp;dueAt||string(date-time)||
|&emsp;&emsp;&emsp;&emsp;returnedAt||string(date-time)||
|&emsp;&emsp;&emsp;&emsp;overdue||boolean||
|&emsp;&emsp;timeline||array|StatusLog|
|&emsp;&emsp;&emsp;&emsp;id||integer(int64)||
|&emsp;&emsp;&emsp;&emsp;reservationId||integer(int64)||
|&emsp;&emsp;&emsp;&emsp;fromStatus||string||
|&emsp;&emsp;&emsp;&emsp;toStatus||string||
|&emsp;&emsp;&emsp;&emsp;operatorId||integer(int64)||
|&emsp;&emsp;&emsp;&emsp;remark||string||
|&emsp;&emsp;&emsp;&emsp;createdAt||string(date-time)||
|&emsp;&emsp;incidents||array|Incident|
|&emsp;&emsp;&emsp;&emsp;id||integer(int64)||
|&emsp;&emsp;&emsp;&emsp;reservationId||integer(int64)||
|&emsp;&emsp;&emsp;&emsp;type||string||
|&emsp;&emsp;&emsp;&emsp;status||string||
|&emsp;&emsp;&emsp;&emsp;amount||number||
|&emsp;&emsp;&emsp;&emsp;reason||string||
|&emsp;&emsp;&emsp;&emsp;handlerId||integer(int64)||
|&emsp;&emsp;&emsp;&emsp;resolution||string||
|&emsp;&emsp;&emsp;&emsp;createdAt||string(date-time)||
|&emsp;&emsp;&emsp;&emsp;resolvedAt||string(date-time)||


**响应示例**:
```javascript
{
	"code": "",
	"message": "",
	"data": {
		"reservation": {
			"id": 0,
			"userId": 0,
			"bookId": 0,
			"copyId": 0,
			"displayName": "",
			"title": "",
			"barcode": "",
			"location": "",
			"openIncidents": 0,
			"status": "",
			"note": "",
			"pickupDeadline": "",
			"createdAt": "",
			"borrowedAt": "",
			"dueAt": "",
			"returnedAt": "",
			"overdue": true
		},
		"timeline": [
			{
				"id": 0,
				"reservationId": 0,
				"fromStatus": "",
				"toStatus": "",
				"operatorId": 0,
				"remark": "",
				"createdAt": ""
			}
		],
		"incidents": [
			{
				"id": 0,
				"reservationId": 0,
				"type": "",
				"status": "",
				"amount": 0,
				"reason": "",
				"handlerId": 0,
				"resolution": "",
				"createdAt": "",
				"resolvedAt": ""
			}
		]
	}
}
```


## 按登录身份统计待办单量


**接口地址**:`/api/reservations/summary`


**请求方式**:`GET`


**请求数据类型**:`application/x-www-form-urlencoded`


**响应数据类型**:`*/*`


**接口描述**:<p>学生只统计本人。逾期是借阅中的子集，待处理异常按预约单去重。</p>



**请求参数**:


暂无


**响应状态**:


| 状态码 | 说明 | schema |
| -------- | -------- | ----- | 
|200|OK|ResultQueueSummary|


**响应参数**:


| 参数名称 | 参数说明 | 类型 | schema |
| -------- | -------- | ----- |----- | 
|code||string||
|message||string||
|data||QueueSummary|QueueSummary|
|&emsp;&emsp;pending||integer(int64)||
|&emsp;&emsp;ready||integer(int64)||
|&emsp;&emsp;borrowed||integer(int64)||
|&emsp;&emsp;overdue||integer(int64)||
|&emsp;&emsp;unresolved||integer(int64)||


**响应示例**:
```javascript
{
	"code": "",
	"message": "",
	"data": {
		"pending": 0,
		"ready": 0,
		"borrowed": 0,
		"overdue": 0,
		"unresolved": 0
	}
}
```


# 04 用户与审计管理


## 修改用户角色或账号状态


**接口地址**:`/api/admin/users/{id}/access`


**请求方式**:`PATCH`


**请求数据类型**:`application/x-www-form-urlencoded,application/json`


**响应数据类型**:`*/*`


**接口描述**:<p>允许角色为 ADMIN。</p>



**请求示例**:


```javascript
{
  "role": "",
  "enabled": true
}
```


**请求参数**:


| 参数名称 | 参数说明 | 请求类型    | 是否必须 | 数据类型 | schema |
| -------- | -------- | ----- | -------- | -------- | ------ |
|id||path|true|integer(int64)||
|userAccess|UserAccess|body|true|UserAccess|UserAccess|
|&emsp;&emsp;role|||true|string||
|&emsp;&emsp;enabled|||true|boolean||


**响应状态**:


| 状态码 | 说明 | schema |
| -------- | -------- | ----- | 
|200|OK|ResultVoid|


**响应参数**:


| 参数名称 | 参数说明 | 类型 | schema |
| -------- | -------- | ----- |----- | 
|code||string||
|message||string||
|data||string||


**响应示例**:
```javascript
{
	"code": "",
	"message": "",
	"data": {}
}
```


## 分页查询用户（不含密码哈希）


**接口地址**:`/api/admin/users`


**请求方式**:`GET`


**请求数据类型**:`application/x-www-form-urlencoded`


**响应数据类型**:`*/*`


**接口描述**:<p>允许角色为 ADMIN。</p>



**请求参数**:


| 参数名称 | 参数说明 | 请求类型    | 是否必须 | 数据类型 | schema |
| -------- | -------- | ----- | -------- | -------- | ------ |
|q||query|false|string||
|page||query|false|integer(int32)||
|size||query|false|integer(int32)||


**响应状态**:


| 状态码 | 说明 | schema |
| -------- | -------- | ----- | 
|200|OK|ResultPageViewUserView|


**响应参数**:


| 参数名称 | 参数说明 | 类型 | schema |
| -------- | -------- | ----- |----- | 
|code||string||
|message||string||
|data||PageViewUserView|PageViewUserView|
|&emsp;&emsp;total||integer(int64)||
|&emsp;&emsp;page||integer(int32)||
|&emsp;&emsp;size||integer(int32)||
|&emsp;&emsp;records||array|UserView|
|&emsp;&emsp;&emsp;&emsp;id||integer(int64)||
|&emsp;&emsp;&emsp;&emsp;username||string||
|&emsp;&emsp;&emsp;&emsp;displayName||string||
|&emsp;&emsp;&emsp;&emsp;role||string||
|&emsp;&emsp;&emsp;&emsp;enabled||boolean||


**响应示例**:
```javascript
{
	"code": "",
	"message": "",
	"data": {
		"total": 0,
		"page": 0,
		"size": 0,
		"records": [
			{
				"id": 0,
				"username": "",
				"displayName": "",
				"role": "",
				"enabled": true
			}
		]
	}
}
```


## 分页查询关键操作日志


**接口地址**:`/api/admin/operation-logs`


**请求方式**:`GET`


**请求数据类型**:`application/x-www-form-urlencoded`


**响应数据类型**:`*/*`


**接口描述**:<p>允许角色为 ADMIN。</p>



**请求参数**:


| 参数名称 | 参数说明 | 请求类型    | 是否必须 | 数据类型 | schema |
| -------- | -------- | ----- | -------- | -------- | ------ |
|page||query|false|integer(int32)||
|size||query|false|integer(int32)||


**响应状态**:


| 状态码 | 说明 | schema |
| -------- | -------- | ----- | 
|200|OK|ResultPageViewOperationLog|


**响应参数**:


| 参数名称 | 参数说明 | 类型 | schema |
| -------- | -------- | ----- |----- | 
|code||string||
|message||string||
|data||PageViewOperationLog|PageViewOperationLog|
|&emsp;&emsp;total||integer(int64)||
|&emsp;&emsp;page||integer(int32)||
|&emsp;&emsp;size||integer(int32)||
|&emsp;&emsp;records||array|OperationLog|
|&emsp;&emsp;&emsp;&emsp;id||integer(int64)||
|&emsp;&emsp;&emsp;&emsp;operatorId||integer(int64)||
|&emsp;&emsp;&emsp;&emsp;action||string||
|&emsp;&emsp;&emsp;&emsp;targetType||string||
|&emsp;&emsp;&emsp;&emsp;targetId||integer(int64)||
|&emsp;&emsp;&emsp;&emsp;remark||string||
|&emsp;&emsp;&emsp;&emsp;createdAt||string(date-time)||


**响应示例**:
```javascript
{
	"code": "",
	"message": "",
	"data": {
		"total": 0,
		"page": 0,
		"size": 0,
		"records": [
			{
				"id": 0,
				"operatorId": 0,
				"action": "",
				"targetType": "",
				"targetId": 0,
				"remark": "",
				"createdAt": ""
			}
		]
	}
}
```


# 05 借阅统计


## 分教材、普通图书与全馆计算借阅周转率


**接口地址**:`/api/statistics/turnover`


**请求方式**:`GET`


**请求数据类型**:`application/x-www-form-urlencoded`


**响应数据类型**:`*/*`


**接口描述**:<p>允许角色为 LIBRARIAN、ADMIN。起止日期均计入，最长两年。期间借出次数除以当前有效馆藏册数，分母为零时周转率为 null。</p>



**请求参数**:


| 参数名称 | 参数说明 | 请求类型    | 是否必须 | 数据类型 | schema |
| -------- | -------- | ----- | -------- | -------- | ------ |
|start||query|true|string(date)||
|end||query|true|string(date)||


**响应状态**:


| 状态码 | 说明 | schema |
| -------- | -------- | ----- | 
|200|OK|ResultTurnoverView|


**响应参数**:


| 参数名称 | 参数说明 | 类型 | schema |
| -------- | -------- | ----- |----- | 
|code||string||
|message||string||
|data||TurnoverView|TurnoverView|
|&emsp;&emsp;start||string(date)||
|&emsp;&emsp;end||string(date)||
|&emsp;&emsp;borrowCount||integer(int64)||
|&emsp;&emsp;currentCirculatingCopies||integer(int64)||
|&emsp;&emsp;turnover||number||
|&emsp;&emsp;unit||string||
|&emsp;&emsp;definition||string||
|&emsp;&emsp;byKind||array|KindTurnover|
|&emsp;&emsp;&emsp;&emsp;kind||string||
|&emsp;&emsp;&emsp;&emsp;borrowCount||integer(int64)||
|&emsp;&emsp;&emsp;&emsp;currentCirculatingCopies||integer(int64)||
|&emsp;&emsp;&emsp;&emsp;turnover||number||


**响应示例**:
```javascript
{
	"code": "",
	"message": "",
	"data": {
		"start": "",
		"end": "",
		"borrowCount": 0,
		"currentCirculatingCopies": 0,
		"turnover": 0,
		"unit": "",
		"definition": "",
		"byKind": [
			{
				"kind": "",
				"borrowCount": 0,
				"currentCirculatingCopies": 0,
				"turnover": 0
			}
		]
	}
}
```


## 按日聚合借阅趋势


**接口地址**:`/api/statistics/trend`


**请求方式**:`GET`


**请求数据类型**:`application/x-www-form-urlencoded`


**响应数据类型**:`*/*`


**接口描述**:<p>允许角色为 LIBRARIAN、ADMIN。</p>



**请求参数**:


| 参数名称 | 参数说明 | 请求类型    | 是否必须 | 数据类型 | schema |
| -------- | -------- | ----- | -------- | -------- | ------ |
|start||query|true|string(date)||
|end||query|true|string(date)||


**响应状态**:


| 状态码 | 说明 | schema |
| -------- | -------- | ----- | 
|200|OK|ResultListMapStringObject|


**响应参数**:


| 参数名称 | 参数说明 | 类型 | schema |
| -------- | -------- | ----- |----- | 
|code||string||
|message||string||
|data||array||


**响应示例**:
```javascript
{
	"code": "",
	"message": "",
	"data": []
}
```


## 统计期间热门书目


**接口地址**:`/api/statistics/popular`


**请求方式**:`GET`


**请求数据类型**:`application/x-www-form-urlencoded`


**响应数据类型**:`*/*`


**接口描述**:<p>允许角色为 LIBRARIAN、ADMIN。</p>



**请求参数**:


| 参数名称 | 参数说明 | 请求类型    | 是否必须 | 数据类型 | schema |
| -------- | -------- | ----- | -------- | -------- | ------ |
|start||query|true|string(date)||
|end||query|true|string(date)||


**响应状态**:


| 状态码 | 说明 | schema |
| -------- | -------- | ----- | 
|200|OK|ResultListMapStringObject|


**响应参数**:


| 参数名称 | 参数说明 | 类型 | schema |
| -------- | -------- | ----- |----- | 
|code||string||
|message||string||
|data||array||


**响应示例**:
```javascript
{
	"code": "",
	"message": "",
	"data": []
}
```


## 实时业务概览


**接口地址**:`/api/statistics/overview`


**请求方式**:`GET`


**请求数据类型**:`application/x-www-form-urlencoded`


**响应数据类型**:`*/*`


**接口描述**:<p>允许角色为 LIBRARIAN、ADMIN。</p>



**请求参数**:


暂无


**响应状态**:


| 状态码 | 说明 | schema |
| -------- | -------- | ----- | 
|200|OK|ResultMapStringObject|


**响应参数**:


| 参数名称 | 参数说明 | 类型 | schema |
| -------- | -------- | ----- |----- | 
|code||string||
|message||string||
|data||object||


**响应示例**:
```javascript
{
	"code": "",
	"message": "",
	"data": {}
}
```


# 06 系统状态与规则


## 查看当前借阅规则


**接口地址**:`/api/rules`


**请求方式**:`GET`


**请求数据类型**:`application/x-www-form-urlencoded`


**响应数据类型**:`*/*`


**接口描述**:


**请求参数**:


暂无


**响应状态**:


| 状态码 | 说明 | schema |
| -------- | -------- | ----- | 
|200|OK|ResultMapStringObject|


**响应参数**:


| 参数名称 | 参数说明 | 类型 | schema |
| -------- | -------- | ----- |----- | 
|code||string||
|message||string||
|data||object||


**响应示例**:
```javascript
{
	"code": "",
	"message": "",
	"data": {}
}
```


## 数据库连通性健康检查


**接口地址**:`/api/health`


**请求方式**:`GET`


**请求数据类型**:`application/x-www-form-urlencoded`


**响应数据类型**:`*/*`


**接口描述**:


**请求参数**:


暂无


**响应状态**:


| 状态码 | 说明 | schema |
| -------- | -------- | ----- | 
|200|OK|ResultMapStringString|


**响应参数**:


| 参数名称 | 参数说明 | 类型 | schema |
| -------- | -------- | ----- |----- | 
|code||string||
|message||string||
|data||object||


**响应示例**:
```javascript
{
	"code": "",
	"message": "",
	"data": {}
}
```