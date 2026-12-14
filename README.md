# QR Code Generator plugin for Joget DX 9

One jar (`target/qrcode-generator-1.0.0.jar`) with three features. ZXing 3.5.3 is embedded, so nothing else is needed.

## 1. QR Code form field (`com.mokxa.joget.qrcode.QrCodeField`)
In the Form Builder it is under **Custom → QR Code**.

| Property | Meaning |
|---|---|
| QR content | Text to encode. `{fieldId}` inserts another field's value, and hash variables work too (`#currentUser.username#`, `#date.yyyy-MM-dd#`). If left empty, the field encodes its own value. |
| Update while typing | Refreshes the QR in the browser as the referenced fields change. |
| Store content | Saves the encoded text in this field's column. It is worked out on the server when the form is saved. |
| Size, error correction (L/M/Q/H), colours, quiet zone | How the QR looks. |
| Show encoded text / download button | Optional extras under the image. |

Example: `ASSET:{asset_code}|{asset_name}|LOC:{location}`

## 2. QR Code datalist formatter (`com.mokxa.joget.qrcode.QrCodeFormatter`)
A column formatter. It encodes the column value, or a template of several columns such as `INV:{invoice_no}|AMT:{amount}`.

## 3. Image URL
`/jw/web/json/plugin/com.mokxa.joget.qrcode.QrCodeField/service?text=...&size=200&ec=M&fg=000000&bg=FFFFFF&margin=2[&download=true]`

This returns a PNG, so you can use it as an `<img>` source in pages inside the app. Joget's CSRF filter rejects requests without a same-origin Referer, so external email clients can't load this URL.

## Build / install
```
mvn clean package            # needs Joget 9.1.2.2 jars in ~/.m2
```
Upload the jar in **Settings → Manage Plugins**, or copy it to `wflow/app_plugins` and restart Joget.
Limits: content up to 2000 bytes, size 64 to 1000 px.

Demo app: `qrdemo` (http://localhost:8081/jw/web/userview/qrdemo/qrdemo/_/assets).
